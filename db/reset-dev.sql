-- 仅用于本机开发环境的数据重置。
-- 警告：此脚本会删除 todo_db 中的全部用户和待办数据，不能用于正式环境或升级已有数据库。
-- 正常空库初始化请使用 src/main/resources/init.sql。

USE todo_db;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `todo`;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- 执行完本脚本后，再按 README 手动执行 src/main/resources/init.sql 重建空表。
