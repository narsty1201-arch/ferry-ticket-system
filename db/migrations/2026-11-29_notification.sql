/*
 * 站内通知表迁移：管理员取消班次时，为受影响乘客写入可查询的消息。
 * 只新增表和索引，不修改现有业务数据。
 */
USE FerryDB;
GO

IF OBJECT_ID(N'dbo.notification', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.notification (
        id              INT IDENTITY(1,1) NOT NULL,
        user_id         INT           NOT NULL,
        schedule_id     INT           NULL,
        order_id        INT           NULL,
        type            NVARCHAR(20)  NOT NULL
            CONSTRAINT DF_notification_type DEFAULT (N'班次取消'),
        content         NVARCHAR(500) NOT NULL,
        is_read         BIT           NOT NULL
            CONSTRAINT DF_notification_read DEFAULT (0),
        create_time     DATETIME      NOT NULL
            CONSTRAINT DF_notification_time DEFAULT (GETDATE()),
        CONSTRAINT PK_notification PRIMARY KEY (id),
        CONSTRAINT CK_notification_type
            CHECK (type IN (N'班次取消',N'订单取消')),
        CONSTRAINT FK_notification_user
            FOREIGN KEY (user_id) REFERENCES dbo.[user](id),
        CONSTRAINT FK_notification_schedule
            FOREIGN KEY (schedule_id) REFERENCES dbo.schedule(id),
        CONSTRAINT FK_notification_order
            FOREIGN KEY (order_id) REFERENCES dbo.[order](id)
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE name='IX_notification_user_read_time'
                 AND object_id=OBJECT_ID(N'dbo.notification'))
    CREATE INDEX IX_notification_user_read_time
        ON dbo.notification(user_id, is_read, create_time);
GO

PRINT N'站内通知表迁移完成。';
GO
