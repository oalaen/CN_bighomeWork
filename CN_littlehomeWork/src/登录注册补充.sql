-- 新加入的用户不能用户名重复
ALTER TABLE `user` ADD UNIQUE KEY uk_user_name (name);