package websock;

import com.alibaba.fastjson.JSON;
import model.ChatMsg;
import model.GroupMsg;
import model.DTO.WSMsgDTO;
import service.chatMsgService;
import service.groupMsgService;
import service.groupService;
import service.userService;

import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
/**
 * 私聊 WebSocket 端点
 * 访问路径：ws://localhost:8080/chatroom/chat?account=账号
 */

@ServerEndpoint("/chat")
public class ChatWebSocket {

    /**
     * 全局在线用户映射列表
     * key:用户账号;  value:对应的websocket会话
     * 静态保证所有实例共享一份MAp
     * ConcurrentHashMap:保证多线程并发安全
     */
    private static final Map<Integer, Session> onlineUsers = new ConcurrentHashMap<>();

    /**
     * 业务层实例
     */
    private final chatMsgService chatMsgService = new chatMsgService();
    private final userService userService = new userService();
    private final groupMsgService groupMsgService = new groupMsgService();
    private final groupService groupService = new groupService();

    /**
     * 连接建立成功时调用
     * @param session 当前会话连接
     */
    @OnOpen
    public void onOpen(Session session) {
        //从连接地址中解析account参数
        //ws://localhost:8080/chatroom/chat?account=账号
        String queryString = session.getQueryString();
        Integer currentAccount = null;
        try{
            //解析query参数
            String[] params = queryString.split("&");
            for(String param : params){
                String[] keyValue = param.split("=");
                if("account".equals(keyValue[0])){
                    currentAccount = Integer.parseInt(keyValue[1]);
                    break;
                }
            }
        }catch (Exception e){
            //参数解析失败，关闭连接
            try{
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY,"账号参数非法"));
            }catch (IOException ex){
                throw new RuntimeException(ex);
            }
            return;
        }

        //校验账号合法性
        if(currentAccount == null || currentAccount <= 0){
            try{
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY,"账号不合法"));
            }catch (IOException e){
                throw new RuntimeException(e);
            }
            return;
        }//if

        //将账号存入当前session的属性，
        session.getUserProperties().put("account", currentAccount);

        //存入在线用户表，新连接会顶掉旧连接
        onlineUsers.put(currentAccount, session);

        //更新数据库用户在线状态为1
        userService.updateStatus(currentAccount,1);

        //【新增】把这条连接登记到在线登记表，由它给监控页推送"上线"事件和最新名单
        OnlineUserRegistry.chatOpened(currentAccount, session);

        System.out.println("用户[" + currentAccount + "]上线，当前在线人数：" + onlineUsers.size());

    }

    /**
     * 收到客户端消息时调用
     * @param session 当前会话
     * @param message 客户端发来的JSON字符串
     */
    @OnMessage
    public void onMessage(Session session, String message) {
        Integer myAccount = (Integer) session.getUserProperties().get("account");

        //统一外层 try-catch ,任何异常都转成错误消息推给前端，不中断连接
        try{
            //将JSON字符串解析为DTO对象
            WSMsgDTO reqDTO = JSON.parseObject(message, WSMsgDTO.class);
            String type = reqDTO.getType();

            //根据消息类型分发处理(之后再添加群聊的)
            switch (type){
                case "private_msg":
                    handlePrivateMsg(session,myAccount,reqDTO);
                    break;
                case "group_msg":
                    handleGroupMsg(session,myAccount,reqDTO);
                    break;
                case "shake":
                    handleShake(session,myAccount,reqDTO);
                    break;
                case "mark_read":
                    handleMarkRead(session,myAccount,reqDTO);
                    break;
                case "get_history":
                    handleGetHistory(session,myAccount,reqDTO);
                    break;
                default:
                    sendError(session,"未知的消息类型");
            }
        }catch (Exception e){
            e.printStackTrace();
            sendError(session,"消息解析失败：" + e.getMessage());
        }
    }

    /**
     * 处理发送私聊消息
     */
    private void handlePrivateMsg(Session session, Integer srcAccount, WSMsgDTO reqDTO){
        Integer rcvAccount = reqDTO.getRcv_account();
        String content = reqDTO.getContent();

        try{
            //调用Service完成消息入库 + 业务校验
            ChatMsg chatMsg = chatMsgService.addPrivateMsg(srcAccount, rcvAccount, content);

            //构造成功响应，返回给发送方
            WSMsgDTO successDTO = new WSMsgDTO();
            successDTO.setType("success");
            successDTO.setChatTime(chatMsg.getChatTime());
            sendToSession(session, successDTO);

            //若接收方在线，实时推送消息
            if(onlineUsers.containsKey(rcvAccount)){
                WSMsgDTO pushDTO = new WSMsgDTO();
                pushDTO.setType("private_msg");
                pushDTO.setSrc_account(srcAccount);
                pushDTO.setRcv_account(rcvAccount);
                pushDTO.setContent(chatMsg.getChatContent());
                pushDTO.setChatTime(chatMsg.getChatTime());
                sendMessageToAccount(rcvAccount,pushDTO);
            }
        }catch(RuntimeException e){
            //Service抛出的校验异常，返回给前端
            sendError(session,e.getMessage());
        }
    }

    /**
     * 处理发送群聊消息：入库后推送给群内其他在线成员
     */
    private void handleGroupMsg(Session session, Integer srcAccount, WSMsgDTO reqDTO) {
        Integer groupId = reqDTO.getGroup_id();
        String content = reqDTO.getContent();
        try {
            if (groupId == null || groupId <= 0) {
                throw new IllegalArgumentException("群组ID不合法");
            }
            if (content == null || content.trim().isEmpty()) {
                throw new IllegalArgumentException("群聊内容不能为空");
            }
            if (!groupService.isMember(groupId, srcAccount)) {
                throw new IllegalArgumentException("你不在该群中");
            }

            GroupMsg msg = new GroupMsg();
            msg.setGroup_id(groupId);
            msg.setSrc_account(srcAccount);
            msg.setChatContent(content.trim());
            msg.setChatTime(new Date());
            msg.setUnread(0);
            groupMsgService.sendGroupMsg(msg);

            // 推送给群内其他在线成员（发送方本地已乐观追加，不再回推给自己）
            WSMsgDTO pushDTO = new WSMsgDTO();
            pushDTO.setType("group_msg");
            pushDTO.setGroup_id(groupId);
            pushDTO.setSrc_account(srcAccount);
            pushDTO.setContent(msg.getChatContent());
            pushDTO.setChatTime(msg.getChatTime());
            for (Integer member : groupService.listMemberAccounts(groupId)) {
                if (!member.equals(srcAccount)) {
                    sendMessageToAccount(member, pushDTO);
                }
            }

            WSMsgDTO successDTO = new WSMsgDTO();
            successDTO.setType("success");
            sendToSession(session, successDTO);
        } catch (RuntimeException e) {
            sendError(session, e.getMessage());
        }
    }

    /**
     * 处理窗口抖动：把抖动事件转发给对方（私聊）或群内其他成员（群聊）
     * 抖动人自己的窗口由前端本地抖动，后端只负责转发
     */
    private void handleShake(Session session, Integer srcAccount, WSMsgDTO reqDTO) {
        try {
            Integer groupId = reqDTO.getGroup_id();
            WSMsgDTO pushDTO = new WSMsgDTO();
            pushDTO.setType("shake");
            pushDTO.setSrc_account(srcAccount);

            if (groupId != null && groupId > 0) {
                if (!groupService.isMember(groupId, srcAccount)) {
                    throw new IllegalArgumentException("你不在该群中");
                }
                pushDTO.setGroup_id(groupId);
                for (Integer member : groupService.listMemberAccounts(groupId)) {
                    if (!member.equals(srcAccount)) {
                        sendMessageToAccount(member, pushDTO);
                    }
                }
            } else {
                int rcvAccount = reqDTO.getRcv_account();
                if (rcvAccount <= 0) {
                    throw new IllegalArgumentException("接收方账号不合法");
                }
                pushDTO.setRcv_account(rcvAccount);
                sendMessageToAccount(rcvAccount, pushDTO);
            }
        } catch (RuntimeException e) {
            sendError(session, e.getMessage());
        }
    }

    /**
     * 处理标记会话已读
     */
    private void handleMarkRead(Session session, Integer viewerAccount, WSMsgDTO reqDTO){
        Integer senderAccount = reqDTO.getSrc_account();

        try{
            int count = chatMsgService.markConversationAsRead(viewerAccount, senderAccount);
            WSMsgDTO successDTO = new WSMsgDTO();
            successDTO.setType("success");
            successDTO.setContent("已标记" + count +"条消息已读");
            sendToSession(session, successDTO);
        }catch (RuntimeException e){
            sendError(session, e.getMessage());
        }
    }

    /**
     * 拉取聊天记录
     */
    private  void handleGetHistory(Session session, Integer myAccount, WSMsgDTO reqDTO){
        //获取对方账号
        Integer targetAccount = reqDTO.getRcv_account();

        try{
            List<ChatMsg> historyList = chatMsgService.getPrivateChatHistory(myAccount,targetAccount);

            WSMsgDTO resultDTO = new WSMsgDTO();
            resultDTO.setType("get_history");
            //FastJSON会自动序列化
            resultDTO.setContent(JSON.toJSONString(historyList));
            sendToSession(session, resultDTO);

        }catch (RuntimeException e){
            sendError(session, e.getMessage());
        }
    }


    /**
     * 连接关闭
     * @param session 当前会话
     */
    @OnClose
    public void onCLose(Session session){
        Integer account = (Integer) session.getUserProperties().get("account");
        if(account != null){
            //将该账号从在线列表中移除
            onlineUsers.remove(account);
            //更新数据库状态为离线
            userService.updateStatus(account, 0);
            //【新增】从在线登记表摘掉这条连接，全部连接都关了才算"下线"，由它推送下线事件
            OnlineUserRegistry.chatClosed(account, session);
            System.out.println("用户[" + account + "]下线,当前在线人数：" + onlineUsers.size());
        }
    }


    /**
     * 连接发生异常
     */
    @OnError
    public void onError(Session session, Throwable error){
        Integer account = (Integer) session.getUserProperties().get("account");
        System.out.println("用户[" + account + "]连接发生异常");
        error.printStackTrace();
    }


    //========通用工具方法==========


    /**
     * 给指定session发送消息
     */
    private void sendToSession(Session session, Object obj){
        try{
            session.getBasicRemote().sendText(JSON.toJSONString(obj));
        }catch (IOException e){
            throw  new RuntimeException("发送消息失败", e);
        }
    }

    /**
     * 给指定账号的在线用户发送消息
     */
    private  void sendMessageToAccount(int account, Object obj){
        Session targetSession = onlineUsers.get(account);
        if(targetSession != null && targetSession.isOpen()){
            sendToSession(targetSession,obj);
        }
    }

    /**
     * 统一发送错误信息
     */
    private  void sendError(Session session, String errorMsg){
        WSMsgDTO errorDTO = new WSMsgDTO();
        errorDTO.setType("error");
        errorDTO.setErrorMsg(errorMsg);
        sendToSession(session,errorDTO);
    }

}
