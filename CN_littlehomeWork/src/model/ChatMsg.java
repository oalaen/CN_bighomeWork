package model;

/**
 * 私聊消息实体类
 */

public class ChatMsg {
    private int id;//消息记录主键
    private String chatContent;//消息内容
    private String chatTime;//消息内容
    private int src_account;//发送方账号
    private int rcv_account;//接收方账号
    private int unread;//消息状态，unread=0表示未读，1表示已读，默认为0

    //无参构造
    public ChatMsg() {}
    //全参构造
    public ChatMsg(int id, String chatContent, String chatTime, int src_account, int rcv_account, int unread){
        this.id = id;
        this.chatContent = chatContent;
        this.chatTime = chatTime;
        this.src_account = src_account;
        this.rcv_account = rcv_account;
        this.unread = unread;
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

    public String getChatTime() {
        return chatTime;
    }

    public void setChatTime(String chatTime) {
        this.chatTime = chatTime;
    }

    public int getSrc_account() {
        return src_account;
    }

    public void setSrc_account(int src_account) {
        this.src_account = src_account;
    }

    public int getRcv_account() {
        return rcv_account;
    }

    public void setRcv_account(int rcv_account) {
        this.rcv_account = rcv_account;
    }

    public int getUnread() {
        return unread;
    }

    public void setUnread(int unread) {
        this.unread = unread;
    }
    //======toString======
    @Override
    public String toString() {
        return "GroupMsg [id=" + id + ", chatContent=" + chatContent + ", chatTime=" + chatTime
                + ", src_account=" + src_account + ", rcv_account=" + rcv_account + ", unread=" + unread + "]";
    }
}
