/* 第 05 批：真实二维码票码
   1) 为缺失或旧格式的票码回填 FT1- 随机令牌；
   2) 建立票码唯一索引，避免同一票码定位到多张票。

   执行前请备份 FerryDB；脚本可重复执行。
   旧票码（QR-订单号-序号、FERRY-订单号-船票ID）即使已打印也仍能被检票端识别。 */
USE FerryDB;
GO
SET NOCOUNT ON;
GO

UPDATE dbo.ticket
SET qr_code = 'FT1-' + UPPER(LEFT(REPLACE(CONVERT(varchar(36), NEWID()), '-', '') + '0000000000000000', 16))
WHERE qr_code IS NULL
   OR LTRIM(RTRIM(qr_code)) = ''
   OR qr_code NOT LIKE 'FT1-%';
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE name = 'UX_ticket_qr' AND object_id = OBJECT_ID('dbo.ticket'))
BEGIN
    CREATE UNIQUE INDEX UX_ticket_qr ON dbo.ticket(qr_code)
        WHERE qr_code IS NOT NULL;
END
GO
