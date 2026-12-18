package model;

public class User {
    private int account;//账号，由数据库自增获得
    private String name;//用户名
    private String password;//密码
    private int unread;//未读消息数
    private int status;//在线状态，在线为1，下线为0

    public int getAccount() {
        return account;
    }

    public void setAccount(int account) {
        this.account = account;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getUnread() {
        return unread;
    }

    public void setUnread(int unread) {
        this.unread = unread;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }
    @Override
    public String toString(){
        return "账号：" + this.getAccount() + "，名称：" + this.getName() +"，密码：" + this.getPassword()
                + "，未读消息数：" + this.getUnread() + "，在线状态：" + this.getStatus();
    }
}
