/*
  班次批量排班配套迁移：
  - 原 UQ_sched_ship_time 把已软删除班次也纳入唯一约束，取消后无法重新排同一时间。
  - 改为只约束 is_deleted=0 的筛选唯一索引，保留防重复能力并允许历史取消记录共存。
  重复执行安全。
*/
USE FerryDB;
GO

IF EXISTS (
    SELECT 1
    FROM sys.key_constraints
    WHERE name = N'UQ_sched_ship_time'
      AND parent_object_id = OBJECT_ID(N'dbo.schedule')
)
BEGIN
    ALTER TABLE dbo.schedule DROP CONSTRAINT UQ_sched_ship_time;
END
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'UX_sched_ship_time_active'
      AND object_id = OBJECT_ID(N'dbo.schedule')
)
BEGIN
    CREATE UNIQUE INDEX UX_sched_ship_time_active
        ON dbo.schedule(ship_id, depart_time)
        WHERE is_deleted = 0;
END
GO
