package websock;

import javax.websocket.CloseReason;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;

/**
 * 在线用户监控 WebSocket 端点
 * 访问路径：ws://localhost:8080/chatroom/monitor?account=账号
 *
 * 它本身不存任何状态，只做两件事：
 * 1. 把连上来的监控页登记到 OnlineUserRegistry；
 * 2. 有人上下线时，由 OnlineUserRegistry 主动把快照推过来。
 *
 * 也就是说：这个类负责"接电话"，OnlineUserRegistry 负责"记事 + 打电话"。
 */
@ServerEndpoint("/monitor")
public class OnlineMonitorWebSocket {

    /**
     * 监控页连上来
     * 登记之后 registry 会立刻推一份完整快照，所以页面一打开就有数据
     */
    @OnOpen
    public void onOpen(Session session) {
        //从连接地址里取 account，只为打日志方便，取不到也不影响功能
        Integer account = parseAccount(session.getQueryString());
        session.getUserProperties().put("account", account);

        OnlineUserRegistry.monitorOpened(session);
        System.out.println("监控页接入[监控者账号：" + account + "]，当前监控连接数："
                + OnlineUserRegistry.monitorCount());
    }

    /**
     * 收到监控页发来的消息
     * 目前只支持一个指令：refresh —— 手动拉一次最新快照
     */
    @OnMessage
    public void onMessage(Session session, String message) {
        if (message != null && message.contains("refresh")) {
            OnlineUserRegistry.refresh(session);
        }
    }

    /**
     * 监控页关掉（关标签页、刷新、断网都会走到这里）
     */
    @OnClose
    public void onClose(Session session) {
        OnlineUserRegistry.monitorClosed(session);
        System.out.println("监控页断开，当前监控连接数：" + OnlineUserRegistry.monitorCount());
    }

    /**
     * 连接异常：打印出来，不影响其他连接
     */
    @OnError
    public void onError(Session session, Throwable error) {
        System.out.println("监控连接发生异常：" + (error == null ? "未知" : error.getMessage()));
        if (error != null) {
            error.printStackTrace();
        }
        //出错了就把这条连接关掉，前端会自动重连
        try {
            if (session != null && session.isOpen()) {
                session.close(new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "监控连接异常"));
            }
        } catch (IOException e) {
            //已经断了，忽略
        }
    }

    /**
     * 从 queryString（account=1001）里解析账号，解析失败返回 null
     */
    private Integer parseAccount(String queryString) {
        if (queryString == null || queryString.isEmpty()) {
            return null;
        }
        try {
            String[] params = queryString.split("&");
            for (String param : params) {
                String[] keyValue = param.split("=");
                if (keyValue.length == 2 && "account".equals(keyValue[0])) {
                    return Integer.parseInt(keyValue[1]);
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return null;
    }
}
