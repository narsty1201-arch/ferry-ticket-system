/* 第 06 批：密码摘要升级
   新密码使用 PBKDF2-HMAC-SHA256（随机盐 + 12 万次迭代），摘要约 90 个字符，
   因此把 password 从 VARCHAR(100) 扩到 VARCHAR(255)。

   历史 MD5 数据不在这里批量改写（T-SQL 无法计算 PBKDF2），
   应用会在用户下一次成功登录时自动升级为新格式，用户无需改密。
   执行前请备份 FerryDB；脚本可重复执行。 */
USE FerryDB;
GO
IF EXISTS (SELECT 1 FROM sys.columns
           WHERE object_id = OBJECT_ID('dbo.[user]')
             AND name = 'password'
             AND max_length < 255)
BEGIN
    ALTER TABLE dbo.[user] ALTER COLUMN password VARCHAR(255) NOT NULL;
END
GO
