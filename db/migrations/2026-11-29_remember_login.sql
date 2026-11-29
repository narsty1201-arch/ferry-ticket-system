/*
 * 7 天记住登录令牌。
 * 数据库仅保存随机令牌的 SHA-256 摘要和签发时的密码摘要，不保存明文令牌。
 * 密码变更、账号禁用或令牌过期后，自动登录会失效。
 */
USE FerryDB;
GO

IF OBJECT_ID(N'dbo.remember_token', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.remember_token (
        id              INT IDENTITY(1,1) NOT NULL,
        user_id         INT           NOT NULL,
        token_hash      CHAR(64)      NOT NULL,
        password_hash   VARCHAR(255)  NOT NULL,
        expires_at      DATETIME      NOT NULL,
        create_time     DATETIME      NOT NULL
            CONSTRAINT DF_remember_token_create DEFAULT (GETDATE()),
        last_used_time  DATETIME      NULL,
        CONSTRAINT PK_remember_token PRIMARY KEY (id),
        CONSTRAINT UQ_remember_token_hash UNIQUE (token_hash),
        CONSTRAINT CK_remember_token_expires CHECK (expires_at > create_time),
        CONSTRAINT FK_remember_token_user FOREIGN KEY (user_id)
            REFERENCES dbo.[user](id) ON DELETE CASCADE
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE name='IX_remember_token_user'
                 AND object_id=OBJECT_ID(N'dbo.remember_token'))
    CREATE INDEX IX_remember_token_user
        ON dbo.remember_token(user_id, expires_at, id);
GO

PRINT N'记住登录令牌表迁移完成。';
GO
