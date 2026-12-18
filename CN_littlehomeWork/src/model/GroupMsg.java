package model;

import java.util.Date;

/**
 * 群聊消息实体类
 */

public class GroupMsg {
    private int id;//记录消息顺序，数据库自增，不用传入新数据
    private String chatContent;//消息内容
    private Date chatTime;//消息发送时间
    private int src_account;//发送方账号
    private int unread;//消息读取状态，0=已读，1=未读，默认未读
    private int group_id;//群组id，目前只有一个群组使用1号id

    //无参构造
    public GroupMsg() {}

    //构造
    public GroupMsg(int id, String chatContent, Date chatTime, int src_account, int unread, int group_id) {
        this.id = id;
        this.chatContent = chatContent;
        this.chatTime = chatTime;
        this.src_account = src_account;
        this.unread = unread;
        this.group_id = group_id;
    }
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getChatContent() {
        return chatContent;
    }

    public void setChatContent(String chatContent) {
        this.chatContent = chatContent;
    }

    public Date getChatTime() {
        return chatTime;
    }

    public void setChatTime(Date chatTime) {
        this.chatTime = chatTime;
    }

    public int getSrc_account() {
        return src_account;
    }

    public void setSrc_account(int src_account) {
        this.src_account = src_account;
    }

    public int getUnread() {
        return unread;
    }

    public void setUnread(int unread) {
        this.unread = unread;
    }

    public int getGroup_id() {
        return group_id;
    }

    public void setGroup_id(int group_id) {
        this.group_id = group_id;
    }
    @Override
    public String toString() {
        return "GroupMsg [id=" + id + ", chatContent=" + chatContent + ", chatTime=" + chatTime
                + ", src_account=" + src_account + ", unread=" + unread + ", group_id=" + group_id + "]";
    }
}
