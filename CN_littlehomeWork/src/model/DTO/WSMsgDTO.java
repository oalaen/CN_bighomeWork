package model.DTO;

import java.util.Date;

/**
 * WebSocket通信消息对象
 * 对应前后端约定的JSON消息格式
 */

public class WSMsgDTO {
    private String type; //消息类型：private_msg / group_msg / mark_read / get_private_history / get_group_history / success / error
    private int src_account;//发送方账号
    private int rcv_account;//接收方账号
    private int group_id;//所属群组ID（群聊消息使用）
    private String content; //消息内容
    private Date chatTime;//发送时间,后端生成后返回给前端
    private String errorMsg;//错误信息（错误响应时使用）

    public WSMsgDTO(){}

    //构造方法
    public WSMsgDTO(String type, int src_account, int rcv_account, String content, Date chatTime, String errorMsg) {
        this.type = type;
        this.src_account = src_account;
        this.rcv_account = rcv_account;
        this.content = content;
        this.chatTime = chatTime;
        this.errorMsg = errorMsg;
    }

    @Override
    public String toString() {
        return "WSMsgDTO{" +
                "type='" + type + '\'' +
                ", src_account=" + src_account +
                ", rcv_account=" + rcv_account +
                ", content='" + content + '\'' +
                ", chatTime=" + chatTime +
                ", errorMsg='" + errorMsg + '\'' +
                '}';
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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

    public int getGroup_id() {
        return group_id;
    }

    public void setGroup_id(int group_id) {
        this.group_id = group_id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Date getChatTime() {
        return chatTime;
    }

    public void setChatTime(Date chatTime) {
        this.chatTime = chatTime;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }
}
