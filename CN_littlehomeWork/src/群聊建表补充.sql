-- 群聊功能补充：群组表、群成员表、群消息未读列与种子数据
USE chatdb;

-- 1. 群组表（若不存在）
CREATE TABLE IF NOT EXISTS `group_info` (
    `group_id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '群组ID',
    `group_name` VARCHAR(32) NOT NULL COMMENT '群名称',
    `create_account` INT NOT NULL COMMENT '创建者账号',
    `create_time`   DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_create (`create_account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群组表';

-- 2. 群成员关系表（若不存在）
CREATE TABLE IF NOT EXISTS `group_member` (
    `group_id`  INT NOT NULL COMMENT '群组ID',
    `account`   INT NOT NULL COMMENT '成员账号',
    `role`      TINYINT DEFAULT 0 COMMENT '角色：0=普通成员，1=群主',
    `join_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '入群时间',
    PRIMARY KEY (`group_id`, `account`),
    INDEX idx_account (`account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群成员关系表';

-- 3. groupmsg 补未读状态列（DAO insert 已使用 unread 字段）
--    若该列已存在，此语句会报 Duplicate column，可忽略
ALTER TABLE `groupmsg` ADD COLUMN `unread` INT DEFAULT 0 COMMENT '未读状态：0=未读，1=已读' AFTER `src_account`;

-- 4. 种子数据：创建一个默认群，并把现有用户全部加入
INSERT INTO group_info(group_name, create_account) VALUES ('大家的聊天室', 1);

INSERT INTO group_member(group_id, account, role)
SELECT g.group_id, u.account, CASE WHEN u.account = g.create_account THEN 1 ELSE 0 END
FROM group_info g
CROSS JOIN `user` u
WHERE NOT EXISTS (
    SELECT 1 FROM group_member m WHERE m.group_id = g.group_id AND m.account = u.account
);
