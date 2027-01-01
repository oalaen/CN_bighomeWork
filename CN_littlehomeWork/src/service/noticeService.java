package service;

import com.alibaba.fastjson.JSON;
import dao.UserDao;
import model.ChatMsg;
import model.DTO.WSMsgDTO;
import model.User;
import websock.OnlineUserRegistry;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统通知业务层
 * 一句话需求：管理员发一条通知，所有用户在与管理员的私聊窗口里都能收到。
 *
 * 实现分两步，缺一不可：
 * 1. 入库：给每个用户各存一条"管理员 -> 他"的私聊消息，这样离线用户下次打开聊天也能看到（不然只推给了在线的人）；
 * 2. 推送：在线用户立刻通过他已有的 WebSocket 连接把这条消息推过去，聊天页不用刷新就出现。
 */
public class noticeService {

    private final chatMsgService chatMsgService = new chatMsgService();
    private final UserDao userDao = new UserDao();

    /**
     * 给除发送者之外的所有注册用户发一条私聊通知
     *
     * @param adminAccount 发送方账号（管理员）
     * @param content      通知内容
     * @return total=一共发给多少人，delivered=其中在线即时收到的人数（同一个人开多个标签页只算 1 人）
     */
    public Map<String, Object> sendNotice(int adminAccount, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("通知内容不能为空");
        }
        //先去掉首尾空白，避免一条全是空格的通知
        String text = content.trim();
        if (text.length() > 500) {
            throw new IllegalArgumentException("通知内容不能超过 500 个字");
        }

        int total = 0;
        int delivered = 0;

        //以数据库 user 表为准，所有注册用户都要收到（不只是在线的人）
        for (User user : userDao.list()) {
            int targetAccount = user.getAccount();
            //自己不发给自己（chatMsgService 也不允许一条消息收发双方是同一个账号）
            if (targetAccount == adminAccount) {
                continue;
            }

            //第一步：入库，相当于"管理员给他发了一条私聊"
            ChatMsg chatMsg = chatMsgService.addPrivateMsg(adminAccount, targetAccount, text);
            total++;

            //第二步：如果他现在在线，就立刻把这条消息推到他那个聊天窗口
            WSMsgDTO pushDTO = new WSMsgDTO();
            pushDTO.setType("private_msg");
            pushDTO.setSrc_account(adminAccount);
            pushDTO.setRcv_account(targetAccount);
            pushDTO.setContent(chatMsg.getChatContent());
            pushDTO.setChatTime(chatMsg.getChatTime());
            if (OnlineUserRegistry.sendToAccount(targetAccount, JSON.toJSONString(pushDTO)) > 0) {
                delivered++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("delivered", delivered);
        return result;
    }
}
