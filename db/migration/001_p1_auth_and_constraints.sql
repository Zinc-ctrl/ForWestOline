-- 现有数据库升级脚本（P1）。
-- 作用：增加 JWT 令牌版本字段、补齐待办字段非空约束、增加用户归属索引。
-- 执行前请先备份数据库；该脚本只应执行一次，不要用它重建表或删除数据。

USE todo_db;

ALTER TABLE `user`
  ADD COLUMN `token_version` int NOT NULL DEFAULT 0 AFTER `nickname`;

UPDATE `todo`
SET `is_done` = 0
WHERE `is_done` IS NULL;

UPDATE `todo`
SET `create_time` = CURRENT_TIMESTAMP
WHERE `create_time` IS NULL;

UPDATE `todo`
SET `update_time` = CURRENT_TIMESTAMP
WHERE `update_time` IS NULL;

ALTER TABLE `todo`
  MODIFY COLUMN `is_done` tinyint NOT NULL DEFAULT 0,
  MODIFY COLUMN `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  MODIFY COLUMN `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  ADD INDEX `idx_todo_user_id` (`user_id`);
