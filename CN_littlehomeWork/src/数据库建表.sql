-- 1. 创建数据库 chatdb
CREATE DATABASE IF NOT EXISTS chatdb DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 使用该数据库
USE chatdb;

-- 2. 创建用户表 user
CREATE TABLE IF NOT EXISTS `user` (
    `account` INT PRIMARY KEY AUTO_INCREMENT COMMENT '账号，主键自增',
    `name` VARCHAR(32) NOT NULL COMMENT '姓名/昵称',
    `password` VARCHAR(64) NOT NULL COMMENT '密码',

    `status` TINYINT DEFAULT 0 COMMENT '在线状态：0=下线，1=在线'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 新加入的用户不能用户名重复
ALTER TABLE `user` ADD UNIQUE KEY uk_user_name (name);


-- 3. 创建好友历史消息表 ChatMsg
CREATE TABLE IF NOT EXISTS `chatMsg` (
    `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '消息记录主键',
    `chatContent` TEXT NOT NULL COMMENT '历史消息内容',
    `chatTime` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '消息发送时间',
    `src_account` INT NOT NULL COMMENT '发送方账号',
    `rcv_account` INT NOT NULL COMMENT '接收方账号',
    `unread` INT DEFAULT 0 COMMENT '未读状态：0=未读，1=已读，默认未读',
    INDEX idx_src_rcv (`src_account`, `rcv_account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='好友单聊历史消息表';

-- 4. 创建群聊历史消息表 GroupMsg
CREATE TABLE IF NOT EXISTS `groupMsg` (
    `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '消息记录主键',
    `chatContent` TEXT NOT NULL COMMENT '历史消息内容',
    `chatTime` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '消息发送时间',
    `src_account` INT NOT NULL COMMENT '发送方账号',
    `unread` INT DEFAULT 0 COMMENT '未读状态：0=未读，1=已读，默认未读',
    `group_id` INT NOT NULL COMMENT '所属群组ID',
    INDEX idx_group_time (`group_id`, `chatTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群聊历史消息表';
-- 5. 群组表
CREATE TABLE IF NOT EXISTS `group_info` (
    `group_id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '群组ID',
    `group_name`    VARCHAR(32) NOT NULL COMMENT '群名称',
    `create_account` INT NOT NULL COMMENT '创建者账号',
    `create_time`   DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_create (`create_account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群组表';

-- 6. 群成员关系表
CREATE TABLE IF NOT EXISTS `group_member` (
    `group_id`  INT NOT NULL COMMENT '群组ID',
    `account`   INT NOT NULL COMMENT '成员账号',
    `role`      TINYINT DEFAULT 0 COMMENT '角色：0=普通成员，1=群主',
    `join_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '入群时间',
    PRIMARY KEY (`group_id`, `account`),
    INDEX idx_account (`account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群成员关系表';

-- 新增管理员账户
insert into user(name, password,  status) values ('admin', '123456', 0);
-- 新增user1账户
insert into user(name, password, status)values('user1','111111',0);