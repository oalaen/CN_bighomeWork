package service;

import dao.GroupMsgDao;
import model.GroupMsg;

import java.util.List;

/**
 * 群聊消息业务服务层
 * 负责群消息发送、历史记录查询、未读统计与已读标记。
 * 未读按「用户 × 群」记录：用户打开群后该群消息标记为已读，
 * 打开期间收到的新消息才记为未读。
 */
public class groupMsgService {

    private final GroupMsgDao groupMsgDao = new GroupMsgDao();

    /**
     * 发送一条群聊消息
     *
     * @param msg 群消息，需设置 group_id、src_account、chatContent
     * @return 数据库生成的消息主键 id
     */
    public int sendGroupMsg(GroupMsg msg) {
        if (msg.getGroup_id() == 0) {
            throw new IllegalArgumentException("所属群 ID 不能为空");
        }
        if (msg.getSrc_account() == 0) {
            throw new IllegalArgumentException("发送方账号不能为空");
        }
        return groupMsgDao.insert(msg);
    }

    /**
     * 查询某群的聊天历史（按发送时间升序）
     */
    public List<GroupMsg> getGroupHistory(Integer groupId) {
        return groupMsgDao.listByGroup(groupId);
    }

    /**
     * 统计某用户在某群的未读消息数
     *
     * @param account  用户账号
     * @param groupId  群 ID
     * @return 未读条数
     */
    /*
    public int getUnreadCount(Integer account, Integer groupId) {
        Integer lastReadId = groupMsgDao.getReadWatermark(account, groupId);
        if (lastReadId == null) {
            lastReadId = 0;
        }
        return groupMsgDao.countUnread(groupId, lastReadId);
    }
*/
    /**
     * 打开群聊：把该用户在该群的已读水位更新到最新一条消息

    public void markRead(Integer account, Integer groupId) {
        Integer maxId = groupMsgDao.getMaxMsgId(groupId);
        if (maxId == null) {
            maxId = 0;
        }
        groupMsgDao.upsertReadWatermark(account, groupId, maxId);
    }*/
}
