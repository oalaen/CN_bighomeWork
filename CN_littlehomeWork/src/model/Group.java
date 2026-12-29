package model;

import java.util.Date;

/**
 * 群组实体类，对应 group_info 表
 */
public class Group {
    private int group_id;      // 群组ID，主键自增
    private String group_name;  // 群名称
    private int create_account;// 创建者账号
    private Date create_time;  // 创建时间

    public Group() {}

    public Group(int group_id, String group_name, int create_account, Date create_time) {
        this.group_id = group_id;
        this.group_name = group_name;
        this.create_account = create_account;
        this.create_time = create_time;
    }

    public int getGroup_id() {
        return group_id;
    }

    public void setGroup_id(int group_id) {
        this.group_id = group_id;
    }

    public String getGroup_name() {
        return group_name;
    }

    public void setGroup_name(String group_name) {
        this.group_name = group_name;
    }

    public int getCreate_account() {
        return create_account;
    }

    public void setCreate_account(int create_account) {
        this.create_account = create_account;
    }

    public Date getCreate_time() {
        return create_time;
    }

    public void setCreate_time(Date create_time) {
        this.create_time = create_time;
    }

    @Override
    public String toString() {
        return "Group [group_id=" + group_id + ", group_name=" + group_name
                + ", create_account=" + create_account + ", create_time=" + create_time + "]";
    }
}
