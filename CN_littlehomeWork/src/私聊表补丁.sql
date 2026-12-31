-- 修复「新增私聊消息数据库异常」：chatmsg 表缺少 unread 列
-- 现象：发送私聊报 新增私聊消息数据库异常
-- 原因：ChatMsgDao.insert 的 SQL 写入了 unread 字段，老版本建表语句里没有该列，
--       MySQL 抛 Unknown column 'unread'，被 DAO 包装成上述运行时异常。
-- 若该列已存在，执行会报 Duplicate column name，可忽略。
USE chatdb;

ALTER TABLE `chatmsg`
    ADD COLUMN `unread` INT DEFAULT 0 COMMENT '未读状态：0=未读，1=已读' AFTER `rcv_account`;
