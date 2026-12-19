package service;

import dao.ChatMsgDao;
import model.ChatMsg;

import java.util.List;

/**
 * 私聊消息业务服务层
 * <p>
 * 职责：私聊消息的发送、历史记录查询、未读查询与已读标记。
 * 本类只面向 ChatMsg 实体和 ChatMsgDao 操作数据库，不持有网络连接、不做界面回调。
 */
public class chatMsgService {

    /** 私聊消息 DAO */
    private final ChatMsgDao chatMsgDao = new ChatMsgDao();

    /**
     * 发送一条私聊消息（默认未读）
     * summery:组装好一条私信放进库里
     *
     * @param msg 待发送消息，需设置发送方 src_account、接收方 rcv_account、消息内容
     * @return 数据库生成的消息主键 id
     */
    public int sendChatMsg(ChatMsg msg) {
        if (msg.getSrc_account() == 0 || msg.getRcv_account() == 0) {
            throw new IllegalArgumentException("发送方和接收方账号不能为空");
        }
        msg.setUnread(0); // 0=未读，1=已读
        return chatMsgDao.insert(msg);
    }

    /**
     * 查询两个账号之间的私聊历史记录（按时间升序）
     *
     * @param accountA 账号 A
     * @param accountB 账号 B
     * @return 两人之间的私聊消息集合
     */
    public List<ChatMsg> getChatHistory(Integer accountA, Integer accountB) {
        return chatMsgDao.listBetween(accountA, accountB);
    }

    /**
     * 查询某账号收到的未读私聊消息
     *
     * @param rcvAccount 接收方账号
     * @return 未读消息集合
     */
    public List<ChatMsg> getUnreadMessages(Integer rcvAccount) {
        return chatMsgDao.listUnread(rcvAccount);
    }

    /**
     * 把某对方发给我的未读消息标记为已读
     *
     * @param rcvAccount 接收方账号（我）
     * @param srcAccount 发送方账号（对方）
     */
    public void markRead(Integer rcvAccount, Integer srcAccount) {
        chatMsgDao.markRead(rcvAccount, srcAccount);
    }
}
