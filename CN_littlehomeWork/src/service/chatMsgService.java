package service;

import dao.ChatMsgDao;
import dao.UserDao;
import model.ChatMsg;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.SimpleTimeZone;

public class chatMsgService {
    ChatMsgDao chatMsgDao = new ChatMsgDao();
    UserDao userDao = new UserDao();

    //新增私聊消息,消息的发送时间由后端生成
    //return chatMsg
    public ChatMsg addPrivateMsg(int src_account, int rcv_account, String chatContent){
        //参数合法性检验，检验聊天内容非空，且账号必须大于0
        if(chatContent == null || chatContent.equals("")){
            throw new IllegalArgumentException("发送的聊天内容不能为空");
        }
        if(src_account <=0 ){
            throw new IllegalArgumentException("发送方账号不合法");
        }
        if(rcv_account <= 0){
            throw new IllegalArgumentException("接收方账号不合法");
        }
        //业务规则校验，不允许用户给自己发送消息
        if(src_account == rcv_account){
            throw new IllegalArgumentException("发送方账号和接收方账号不能相等");
        }
        //用户存在性校验
        if(userDao.getByAccount(src_account) == null){
            throw new IllegalArgumentException("发送方账户不存在");
        }
        if(userDao.getByAccount(rcv_account) == null){
            throw new IllegalArgumentException("接收方账户不存在");
        }
        //组装消息对象

        ChatMsg chatMsg = new ChatMsg(chatContent,new Date(),src_account,rcv_account,0);
        //新增消息
        chatMsgDao.insert(chatMsg);
        return chatMsg;
    }

    //查询两人完整聊天历史
    public List<ChatMsg> getPrivateChatHistory(int src_account, int rcv_account){
        //检查账号合法性
        if(src_account <=0 ){
            throw new IllegalArgumentException("发送方账号不合法");
        }
        if(rcv_account <= 0){
            throw new IllegalArgumentException("接收方账号不合法");
        }
        //业务规则校验，不允许用户给自己发送消息
        if(src_account == rcv_account){
            throw new IllegalArgumentException("发送方账号和接收方账号不能相等");
        }
        return chatMsgDao.getAllMsgOrder(src_account,rcv_account);
    }

    //标记该会话消息为已读，返回受影响条数
    public int markConversationAsRead(int src_account, int rcv_account){
        //检查账号合法性
        if(src_account <=0 ){
            throw new IllegalArgumentException("发送方账号不合法");
        }
        if(rcv_account <= 0){
            throw new IllegalArgumentException("接收方账号不合法");
        }
        //业务规则校验，不允许用户给自己发送消息
        if(src_account == rcv_account){
            throw new IllegalArgumentException("发送方账号和接收方账号不能相等");
        }
        return chatMsgDao.updateStatus(src_account,rcv_account,1);
    }

    //统计和某个好友的未读消息总数
    public int countUnreadMsg(int src_account, int rcv_account){
        //检查账号合法性
        if(src_account <=0 ){
            throw new IllegalArgumentException("发送方账号不合法");
        }
        if(rcv_account <= 0){
            throw new IllegalArgumentException("接收方账号不合法");
        }
        //业务规则校验，不允许用户给自己发送消息
        if(src_account == rcv_account){
            throw new IllegalArgumentException("发送方账号和接收方账号不能相等");
        }
        return chatMsgDao.countUnread(src_account,rcv_account,0);
    }



}
