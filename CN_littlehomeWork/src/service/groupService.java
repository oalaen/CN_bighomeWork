package service;

import dao.GroupDao;
import dao.UserDao;
import model.Group;
import model.User;

import java.util.List;
import java.util.Map;

/**
 * 群组业务服务层
 * 负责：我所在的群列表、群成员查询、成员身份校验、建群、邀请入群
 */
public class groupService {

    private final GroupDao groupDao = new GroupDao();
    private final UserDao userDao = new UserDao();

    /**
     * 查询某用户加入的全部群组
     */
    public List<Group> listMyGroups(Integer account) {
        if (account == null || account <= 0) {
            throw new IllegalArgumentException("账号不合法");
        }
        return groupDao.listMyGroups(account);
    }

    /**
     * 查询某群成员信息（账号、昵称、角色）
     */
    public List<Map<String, Object>> listMembers(Integer groupId) {
        if (groupId == null || groupId <= 0) {
            throw new IllegalArgumentException("群组ID不合法");
        }
        return groupDao.listMembers(groupId);
    }

    /**
     * 判断某用户是否为指定群的成员
     */
    public boolean isMember(Integer groupId, Integer account) {
        if (groupId == null || account == null || groupId <= 0 || account <= 0) {
            return false;
        }
        return groupDao.listMemberAccounts(groupId).contains(account);
    }

    /**
     * 查询某群的全部成员账号（供 WebSocket 群消息推送使用）
     */
    public List<Integer> listMemberAccounts(Integer groupId) {
        if (groupId == null || groupId <= 0) {
            return new java.util.ArrayList<>();
        }
        return groupDao.listMemberAccounts(groupId);
    }

    /**
     * 新建群组，并把创建者以群主身份加入该群
     *
     * @param groupName 群名称
     * @param account   创建者账号
     * @return 新建的群组实体
     */
    public Group createGroup(String groupName, Integer account) {
        if (account == null || account <= 0) {
            throw new IllegalArgumentException("账号不合法");
        }
        if (groupName == null || groupName.trim().isEmpty()) {
            throw new IllegalArgumentException("群名称不能为空");
        }
        String name = groupName.trim();
        if (name.length() > 32) {
            throw new IllegalArgumentException("群名称过长（最多32字）");
        }
        int groupId = groupDao.insertGroup(name, account);
        groupDao.addMember(groupId, account, 1); // 1=群主
        Group group = new Group();
        group.setGroup_id(groupId);
        group.setGroup_name(name);
        group.setCreate_account(account);
        return group;
    }

    /**
     * 邀请用户加入指定群
     *
     * @param groupId       群组ID
     * @param inviterAccount 邀请人（必须是群成员）
     * @param inviteeAccount 被邀请人账号
     */
    public void inviteMember(Integer groupId, Integer inviterAccount, Integer inviteeAccount) {
        if (groupId == null || groupId <= 0) {
            throw new IllegalArgumentException("群组ID不合法");
        }
        if (inviterAccount == null || inviterAccount <= 0) {
            throw new IllegalArgumentException("邀请人账号不合法");
        }
        if (inviteeAccount == null || inviteeAccount <= 0) {
            throw new IllegalArgumentException("被邀请人账号不合法");
        }
        if (!isMember(groupId, inviterAccount)) {
            throw new IllegalArgumentException("你不在该群中，无法邀请成员");
        }
        User invitee = userDao.getByAccount(inviteeAccount);
        if (invitee == null) {
            throw new IllegalArgumentException("被邀请的用户不存在");
        }
        if (isMember(groupId, inviteeAccount)) {
            throw new IllegalArgumentException("该用户已经在群里");
        }
        groupDao.addMember(groupId, inviteeAccount, 0); // 0=普通成员
    }
}
