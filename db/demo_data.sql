/*
 * FerryDB 完整演示数据（可重复执行）
 *
 * 用途：课程验收 / 答辩演示。执行后会清空现有业务数据，再灌入覆盖全部状态的仿真数据。
 * 环境：SQL Server 2019/2022，先执行 schema.sql 建表。
 * 账号：admin / seller1 / seller2 / pass1 / pass2 / pass3，密码均为 123456。
 *
 * 时间全部相对执行时刻生成：
 *   - 昨天：已完成的班次与历史订单
 *   - 今天：30 分钟后发船（可立即检票）、90 分钟后发船（可退票/待支付）、4~7 小时后发船
 *   - 明天 / 后天 / 大后天：可购票、可改签、待发布班次
 * 演示前重新执行本脚本即可刷新所有时间点。
 */
USE FerryDB;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    /* 1. 按外键顺序清空现有业务数据 */
    DELETE FROM dbo.remember_token;
    DELETE FROM dbo.user_admin_log;
    DELETE FROM dbo.notification;
    DELETE FROM dbo.change_log;
    DELETE FROM dbo.payment_log;
    DELETE FROM dbo.check_in;
    DELETE FROM dbo.ticket;
    DELETE FROM dbo.[order];
    DELETE FROM dbo.seat;
    DELETE FROM dbo.schedule;
    DELETE FROM dbo.ship_seat;
    DELETE FROM dbo.ship;
    DELETE FROM dbo.route;
    DELETE FROM dbo.[user];

    DBCC CHECKIDENT ('dbo.remember_token', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.user_admin_log', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.notification', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.change_log', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.payment_log', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.check_in', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.ticket', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.[order]', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.seat', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.schedule', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.ship_seat', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.ship', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.route', RESEED, 0) WITH NO_INFOMSGS;
    DBCC CHECKIDENT ('dbo.[user]', RESEED, 0) WITH NO_INFOMSGS;

    /* 2. 账号：1 管理员、2 售票员、4 乘客（含 1 个停用账号用于用户管理演示） */
    SET IDENTITY_INSERT dbo.[user] ON;
    INSERT INTO dbo.[user](id,username,password,role,real_name,phone,id_card,status,fail_count,create_time) VALUES
    (1,'admin','e10adc3949ba59abbe56e057f20f883e','admin',N'系统管理员','13800000001','110101199001010015','normal',0,DATEADD(DAY,-120,GETDATE())),
    (2,'seller1','e10adc3949ba59abbe56e057f20f883e','seller',N'张三','13800000002','110101199202020025','normal',0,DATEADD(DAY,-120,GETDATE())),
    (3,'seller2','e10adc3949ba59abbe56e057f20f883e','seller',N'李四','13800000003','110101199303030038','normal',0,DATEADD(DAY,-120,GETDATE())),
    (4,'pass1','e10adc3949ba59abbe56e057f20f883e','passenger',N'王晓明','13812345678','320681199504027538','normal',0,DATEADD(DAY,-60,GETDATE())),
    (5,'pass2','e10adc3949ba59abbe56e057f20f883e','passenger',N'李静','13987654321','320681199606061235','normal',0,DATEADD(DAY,-45,GETDATE())),
    (6,'pass3','e10adc3949ba59abbe56e057f20f883e','passenger',N'赵强','13711112222','320681198808083454','normal',0,DATEADD(DAY,-30,GETDATE())),
    (7,'pass4','e10adc3949ba59abbe56e057f20f883e','passenger',N'陈晨','13600001111','320681200101019870','disabled',0,DATEADD(DAY,-10,GETDATE()));
    SET IDENTITY_INSERT dbo.[user] OFF;

    /* 3. 航线与船舶（含 1 条停用航线、1 艘停用船舶） */
    SET IDENTITY_INSERT dbo.route ON;
    INSERT INTO dbo.route(id,route_name,start_port,end_port,duration_min,description,status,is_deleted) VALUES
    (1,N'机场快线',N'码头A',N'码头B',90,N'码头与机场之间的快速通勤航线','active',0),
    (2,N'海岛观光',N'码头A',N'码头C',120,N'串联主岛与离岛的观光航线','active',0),
    (3,N'夜航专线',N'码头B',N'码头A',100,N'夜间跨港通勤航线','active',0),
    (4,N'跨海通勤',N'码头C',N'码头B',70,N'早晚高峰通勤航线','active',0),
    (5,N'环岛慢游',N'码头A',N'码头D',150,N'季节性观光航线，当前停用','closed',0);
    SET IDENTITY_INSERT dbo.route OFF;

    SET IDENTITY_INSERT dbo.ship ON;
    INSERT INTO dbo.ship(id,ship_name,total_seats,ship_type,description,status,is_deleted) VALUES
    (1,N'海鸥号',100,N'普通船',N'日常通勤客船','active',0),
    (2,N'远航号',120,N'高速船',N'高速客船，主要执飞机场快线','active',0),
    (3,N'蓝鲸号',60,N'豪华船',N'观光客船，座位宽敞','active',0),
    (4,N'晨曦号',80,N'普通船',N'早班与傍晚通勤船','active',0),
    (5,N'海风号',90,N'高速船',N'年度检修，暂时停用','disabled',0);
    SET IDENTITY_INSERT dbo.ship OFF;

    /* 4. 船舶座位表（每艘船按总座位数生成 A1、A2……） */
    DECLARE @shipId INT, @shipSeats INT, @i INT, @seatNo VARCHAR(10);
    DECLARE ship_cur CURSOR LOCAL FAST_FORWARD FOR
        SELECT id,total_seats FROM dbo.ship ORDER BY id;
    OPEN ship_cur;
    FETCH NEXT FROM ship_cur INTO @shipId,@shipSeats;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        SET @i = 1;
        WHILE @i <= @shipSeats
        BEGIN
            SET @seatNo = CHAR(65 + (@i-1)/10) + CAST(((@i-1)%10)+1 AS VARCHAR(2));
            INSERT INTO dbo.ship_seat(ship_id,seat_no,seat_type)
            VALUES (@shipId,@seatNo,N'普通座');
            SET @i = @i + 1;
        END
        FETCH NEXT FROM ship_cur INTO @shipId,@shipSeats;
    END
    CLOSE ship_cur;
    DEALLOCATE ship_cur;

    /* 5. 班次：历史、今天、未来、取消、待发布 */
    DECLARE @now DATETIME = GETDATE();
    DECLARE @yest DATETIME = DATEADD(DAY,-1,CAST(GETDATE() AS DATE));
    DECLARE @tom DATETIME = DATEADD(DAY,1,CAST(GETDATE() AS DATE));
    DECLARE @d2 DATETIME = DATEADD(DAY,2,CAST(GETDATE() AS DATE));
    DECLARE @d3 DATETIME = DATEADD(DAY,3,CAST(GETDATE() AS DATE));
    DECLARE @t1 DATETIME = DATEADD(MINUTE,30,@now);
    DECLARE @t2 DATETIME = DATEADD(MINUTE,90,@now);
    DECLARE @t3 DATETIME = DATEADD(HOUR,4,@now);
    DECLARE @t4 DATETIME = DATEADD(HOUR,7,@now);
    DECLARE @t5 DATETIME = DATEADD(HOUR,9,@tom);
    DECLARE @t6 DATETIME = DATEADD(HOUR,14,@d2);
    DECLARE @t7 DATETIME = DATEADD(HOUR,19,@d3);
    DECLARE @c1 DATETIME = DATEADD(HOUR,5,@now);
    DECLARE @p1 DATETIME = DATEADD(HOUR,9,@yest);
    DECLARE @p2 DATETIME = DATEADD(HOUR,15,@yest);

    SET IDENTITY_INSERT dbo.schedule ON;
    INSERT INTO dbo.schedule(id,route_id,ship_id,depart_time,arrive_time,price,total_seats,sold_seats,status,is_deleted,create_time) VALUES
    (101,1,1,@p1,DATEADD(MINUTE,90,@p1),80,100,0,N'已完成',0,DATEADD(DAY,-3,@p1)),
    (102,2,3,@p2,DATEADD(MINUTE,120,@p2),120,60,0,N'已完成',0,DATEADD(DAY,-3,@p2)),
    (103,1,2,@t1,DATEADD(MINUTE,90,@t1),80,120,0,N'售票中',0,DATEADD(DAY,-2,@t1)),
    (104,2,3,@t2,DATEADD(MINUTE,120,@t2),120,60,0,N'售票中',0,DATEADD(DAY,-2,@t2)),
    (105,3,1,@t3,DATEADD(MINUTE,100,@t3),60,100,0,N'售票中',0,DATEADD(DAY,-2,@t3)),
    (106,1,4,@t4,DATEADD(MINUTE,90,@t4),80,80,0,N'售票中',0,DATEADD(DAY,-1,@t4)),
    (107,2,2,@t5,DATEADD(MINUTE,120,@t5),120,120,0,N'售票中',0,DATEADD(DAY,-1,@t5)),
    (108,2,3,@t6,DATEADD(MINUTE,120,@t6),120,60,0,N'售票中',0,DATEADD(DAY,-1,@t6)),
    (109,4,4,@c1,DATEADD(MINUTE,70,@c1),55,80,0,N'已取消',1,DATEADD(DAY,-5,@c1)),
    (110,3,2,@t7,DATEADD(MINUTE,100,@t7),60,120,0,N'待发布',0,@t7);
    SET IDENTITY_INSERT dbo.schedule OFF;

    /* 6. 每个未删除班次生成对应座位 */
    DECLARE @schedId INT, @schedSeats INT, @k INT, @seatNo2 VARCHAR(10);
    DECLARE sched_cur CURSOR LOCAL FAST_FORWARD FOR
        SELECT id,total_seats FROM dbo.schedule ORDER BY id;
    OPEN sched_cur;
    FETCH NEXT FROM sched_cur INTO @schedId,@schedSeats;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        SET @k = 1;
        WHILE @k <= @schedSeats
        BEGIN
            SET @seatNo2 = CHAR(65 + (@k-1)/10) + CAST(((@k-1)%10)+1 AS VARCHAR(2));
            INSERT INTO dbo.seat(schedule_id,seat_no,seat_status)
            VALUES (@schedId,@seatNo2,N'可售');
            SET @k = @k + 1;
        END
        FETCH NEXT FROM sched_cur INTO @schedId,@schedSeats;
    END
    CLOSE sched_cur;
    DEALLOCATE sched_cur;

    /* 7. 订单：覆盖待支付、已支付、已检票、已完成、已退票、已取消 */
    SET IDENTITY_INSERT dbo.[order] ON;
    INSERT INTO dbo.[order](id,order_no,schedule_id,passenger_id,seller_id,total_amount,status,
        create_time,pay_time,cancel_time,refund_amount,refund_reason,refund_time,refund_eta) VALUES
    (1001,'FD20261129001',103,4,NULL,80,N'已支付',
        DATEADD(MINUTE,-20,@now),DATEADD(MINUTE,-20,@now),NULL,NULL,NULL,NULL,NULL),
    (1002,'FD20261129002',104,5,NULL,240,N'已支付',
        DATEADD(MINUTE,-40,@now),DATEADD(MINUTE,-40,@now),NULL,NULL,NULL,NULL,NULL),
    (1003,'FD20261129003',104,4,NULL,120,N'待支付',
        DATEADD(SECOND,-30,@now),NULL,NULL,NULL,NULL,NULL,NULL),
    (1004,'FD20261129004',106,6,NULL,80,N'已支付',
        DATEADD(MINUTE,-60,@now),DATEADD(MINUTE,-60,@now),NULL,NULL,NULL,NULL,NULL),
    (1005,'FD20261129005',107,4,NULL,120,N'已支付',
        DATEADD(DAY,-1,@now),DATEADD(DAY,-1,@now),NULL,NULL,NULL,NULL,NULL),
    (1006,'FD20261129006',101,5,NULL,80,N'已完成',
        DATEADD(DAY,-2,@now),DATEADD(DAY,-2,@now),NULL,NULL,NULL,NULL,NULL),
    (1007,'FD20261129007',102,6,NULL,240,N'已完成',
        DATEADD(DAY,-2,@now),DATEADD(DAY,-2,@now),NULL,NULL,NULL,NULL,NULL),
    (1008,'FD20261129008',109,5,NULL,55,N'已退票',
        DATEADD(HOUR,-5,@now),DATEADD(HOUR,-5,@now),DATEADD(HOUR,-3,@now),55,N'班次取消系统自动退票',
        DATEADD(HOUR,-3,@now),DATEADD(DAY,3,@now)),
    (1009,'FD20261129009',109,6,NULL,55,N'已退票',
        DATEADD(HOUR,-5,@now),DATEADD(HOUR,-5,@now),DATEADD(HOUR,-3,@now),55,N'班次取消系统自动退票',
        DATEADD(HOUR,-3,@now),DATEADD(DAY,3,@now)),
    (1010,'FD20261129010',104,5,NULL,120,N'已取消',
        DATEADD(HOUR,-2,@now),NULL,DATEADD(MINUTE,-115,@now),NULL,NULL,NULL,NULL),
    (1011,'FD20261129011',104,6,NULL,120,N'已退票',
        DATEADD(HOUR,-3,@now),DATEADD(HOUR,-3,@now),DATEADD(MINUTE,-10,@now),96,N'行程变更',
        DATEADD(MINUTE,-10,@now),DATEADD(DAY,3,@now)),
    (1012,'FD20261129012',106,NULL,2,160,N'已支付',
        DATEADD(MINUTE,-50,@now),DATEADD(MINUTE,-50,@now),NULL,NULL,NULL,NULL,NULL),
    (1013,'FD20261129013',105,5,NULL,60,N'已支付',
        DATEADD(HOUR,-2,@now),DATEADD(HOUR,-2,@now),NULL,NULL,NULL,NULL,NULL),
    (1014,'FD20261129014',101,NULL,3,80,N'已完成',
        DATEADD(DAY,-2,@now),DATEADD(DAY,-2,@now),NULL,NULL,NULL,NULL,NULL),
    (1015,'FD20261129015',103,6,2,80,N'已退票',
        DATEADD(HOUR,-4,@now),DATEADD(HOUR,-4,@now),DATEADD(MINUTE,-10,@now),64,N'临时行程变更（扣 20% 手续费）',
        DATEADD(MINUTE,-10,@now),DATEADD(DAY,3,@now)),
    (1016,'FD20261129016',107,5,3,120,N'已支付',
        DATEADD(HOUR,-3,@now),DATEADD(HOUR,-3,@now),NULL,NULL,NULL,NULL,NULL);
    SET IDENTITY_INSERT dbo.[order] OFF;

    /* 8. 船票：每张票一个唯一票码，座位与订单一一对应 */
    SET IDENTITY_INSERT dbo.ticket ON;
    INSERT INTO dbo.ticket(id,order_id,schedule_id,seat_id,passenger_name,id_card,passenger_phone,price,status,qr_code,create_time) VALUES
    (2001,1001,103,(SELECT id FROM dbo.seat WHERE schedule_id=103 AND seat_no='A1'),
        N'王晓明','320681199504027538','13812345678',80,N'已支付','FT1-DEMO0001',DATEADD(MINUTE,-20,@now)),
    (2002,1002,104,(SELECT id FROM dbo.seat WHERE schedule_id=104 AND seat_no='A1'),
        N'李静','320681199606061235','13987654321',120,N'已支付','FT1-DEMO0002',DATEADD(MINUTE,-40,@now)),
    (2003,1002,104,(SELECT id FROM dbo.seat WHERE schedule_id=104 AND seat_no='A2'),
        N'李明','320681199707072347','13987654322',120,N'已支付','FT1-DEMO0003',DATEADD(MINUTE,-40,@now)),
    (2004,1003,104,(SELECT id FROM dbo.seat WHERE schedule_id=104 AND seat_no='A3'),
        N'孙悦','320681199812123329','13855556666',120,N'待支付','FT1-DEMO0004',DATEADD(SECOND,-30,@now)),
    (2005,1004,106,(SELECT id FROM dbo.seat WHERE schedule_id=106 AND seat_no='A1'),
        N'赵强','320681198808083454','13711112222',80,N'已支付','FT1-DEMO0005',DATEADD(MINUTE,-60,@now)),
    (2006,1005,107,(SELECT id FROM dbo.seat WHERE schedule_id=107 AND seat_no='A1'),
        N'王晓明','320681199504027538','13812345678',120,N'已支付','FT1-DEMO0006',DATEADD(DAY,-1,@now)),
    (2007,1006,101,(SELECT id FROM dbo.seat WHERE schedule_id=101 AND seat_no='A1'),
        N'李静','320681199606061235','13987654321',80,N'已检票','FT1-DEMO0007',DATEADD(DAY,-2,@now)),
    (2008,1007,102,(SELECT id FROM dbo.seat WHERE schedule_id=102 AND seat_no='A1'),
        N'赵强','320681198808083454','13711112222',120,N'已检票','FT1-DEMO0008',DATEADD(DAY,-2,@now)),
    (2009,1007,102,(SELECT id FROM dbo.seat WHERE schedule_id=102 AND seat_no='A2'),
        N'刘芳','320681199909094560','13722223333',120,N'已检票','FT1-DEMO0009',DATEADD(DAY,-2,@now)),
    (2010,1008,109,(SELECT id FROM dbo.seat WHERE schedule_id=109 AND seat_no='A1'),
        N'李静','320681199606061235','13987654321',55,N'已退票','FT1-DEMO0010',DATEADD(HOUR,-5,@now)),
    (2011,1009,109,(SELECT id FROM dbo.seat WHERE schedule_id=109 AND seat_no='A2'),
        N'赵强','320681198808083454','13711112222',55,N'已退票','FT1-DEMO0011',DATEADD(HOUR,-5,@now)),
    (2012,1010,104,(SELECT id FROM dbo.seat WHERE schedule_id=104 AND seat_no='A4'),
        N'李静','320681199606061235','13987654321',120,N'已取消','FT1-DEMO0012',DATEADD(HOUR,-2,@now)),
    (2013,1011,104,(SELECT id FROM dbo.seat WHERE schedule_id=104 AND seat_no='A5'),
        N'赵强','320681198808083454','13711112222',120,N'已退票','FT1-DEMO0013',DATEADD(HOUR,-3,@now)),
    (2014,1012,106,(SELECT id FROM dbo.seat WHERE schedule_id=106 AND seat_no='A2'),
        N'陈海','320681198501011122','13511112222',80,N'已支付','FT1-DEMO0014',DATEADD(MINUTE,-50,@now)),
    (2015,1012,106,(SELECT id FROM dbo.seat WHERE schedule_id=106 AND seat_no='A3'),
        N'林静','320681198702023349','13511113333',80,N'已支付','FT1-DEMO0015',DATEADD(MINUTE,-50,@now)),
    (2016,1013,105,(SELECT id FROM dbo.seat WHERE schedule_id=105 AND seat_no='A1'),
        N'李静','320681199606061235','13987654321',60,N'已支付','FT1-DEMO0016',DATEADD(HOUR,-2,@now)),
    (2017,1014,101,(SELECT id FROM dbo.seat WHERE schedule_id=101 AND seat_no='A2'),
        N'周伟','320681199311115566','13633334444',80,N'已检票','FT1-DEMO0017',DATEADD(DAY,-2,@now)),
    (2018,1015,103,(SELECT id FROM dbo.seat WHERE schedule_id=103 AND seat_no='A2'),
        N'赵强','320681198808083454','13711112222',80,N'已退票','FT1-DEMO0018',DATEADD(HOUR,-4,@now)),
    (2019,1016,107,(SELECT id FROM dbo.seat WHERE schedule_id=107 AND seat_no='A2'),
        N'李静','320681199606061235','13987654321',120,N'已支付','FT1-DEMO0019',DATEADD(HOUR,-3,@now));
    SET IDENTITY_INSERT dbo.ticket OFF;

    /* 9. 座位状态与班次已售数按船票自动对齐 */
    UPDATE se SET seat_status=N'已售', lock_time=NULL
    FROM dbo.seat se JOIN dbo.ticket t ON t.seat_id=se.id
    WHERE t.status IN (N'已支付',N'已检票');

    UPDATE se SET seat_status=N'锁定', lock_time=DATEADD(SECOND,-30,@now)
    FROM dbo.seat se JOIN dbo.ticket t ON t.seat_id=se.id
    WHERE t.status=N'待支付';

    UPDATE s SET sold_seats=(
        SELECT COUNT(*) FROM dbo.ticket t
        WHERE t.schedule_id=s.id AND t.status IN (N'已支付',N'已检票'))
    FROM dbo.schedule s;

    /* 10. 检票记录：历史成功 4 次、提前检票失败 1 次 */
    SET IDENTITY_INSERT dbo.check_in ON;
    INSERT INTO dbo.check_in(id,ticket_id,seller_id,check_time,status,fail_reason) VALUES
    (3001,2007,2,CAST(DATEADD(MINUTE,-10,@p1) AS DATETIME),N'成功',NULL),
    (3002,2008,2,CAST(DATEADD(MINUTE,-5,@p2) AS DATETIME),N'成功',NULL),
    (3003,2009,2,CAST(DATEADD(MINUTE,-4,@p2) AS DATETIME),N'成功',NULL),
    (3004,2017,3,CAST(DATEADD(MINUTE,-8,@p1) AS DATETIME),N'成功',NULL),
    (3005,2005,2,DATEADD(MINUTE,-5,@now),N'失败',N'检票尚未开始（发船前 60 分钟开放）');
    SET IDENTITY_INSERT dbo.check_in OFF;

    /* 11. 资金流水：支付、退票、改签差价 */
    SET IDENTITY_INSERT dbo.payment_log ON;
    INSERT INTO dbo.payment_log(id,order_id,order_no,type,amount,direction,remark,create_time) VALUES
    (4001,1001,'FD20261129001',N'支付',80,'in',N'乘客在线支付',DATEADD(MINUTE,-20,@now)),
    (4002,1002,'FD20261129002',N'支付',240,'in',N'乘客在线支付（2 张）',DATEADD(MINUTE,-40,@now)),
    (4003,1004,'FD20261129004',N'支付',80,'in',N'乘客在线支付',DATEADD(MINUTE,-60,@now)),
    (4004,1005,'FD20261129005',N'支付',120,'in',N'乘客在线支付',DATEADD(DAY,-1,@now)),
    (4005,1006,'FD20261129006',N'支付',80,'in',N'乘客在线支付',DATEADD(DAY,-2,@now)),
    (4006,1007,'FD20261129007',N'支付',240,'in',N'乘客在线支付（2 张）',DATEADD(DAY,-2,@now)),
    (4007,1008,'FD20261129008',N'支付',55,'in',N'乘客在线支付',DATEADD(HOUR,-5,@now)),
    (4008,1008,'FD20261129008',N'退票退款',55,'out',N'班次取消系统自动退票',DATEADD(HOUR,-3,@now)),
    (4009,1009,'FD20261129009',N'支付',55,'in',N'乘客在线支付',DATEADD(HOUR,-5,@now)),
    (4010,1009,'FD20261129009',N'退票退款',55,'out',N'班次取消系统自动退票',DATEADD(HOUR,-3,@now)),
    (4011,1011,'FD20261129011',N'支付',120,'in',N'乘客在线支付',DATEADD(HOUR,-3,@now)),
    (4012,1011,'FD20261129011',N'退票退款',96,'out',N'行程变更（扣 20% 手续费）',DATEADD(MINUTE,-10,@now)),
    (4013,1012,'FD20261129012',N'支付',160,'in',N'售票员代客支付（2 张）',DATEADD(MINUTE,-50,@now)),
    (4014,1013,'FD20261129013',N'支付',120,'in',N'乘客在线支付',DATEADD(HOUR,-2,@now)),
    (4015,1013,'FD20261129013',N'改签退款',60,'out',N'改签至更低价班次，退回差价',DATEADD(MINUTE,-90,@now)),
    (4016,1014,'FD20261129014',N'支付',80,'in',N'售票员代客支付',DATEADD(DAY,-2,@now)),
    (4017,1015,'FD20261129015',N'支付',80,'in',N'售票员代客支付',DATEADD(HOUR,-4,@now)),
    (4018,1015,'FD20261129015',N'退票退款',64,'out',N'临时行程变更（扣 20% 手续费）',DATEADD(MINUTE,-10,@now)),
    (4019,1016,'FD20261129016',N'支付',120,'in',N'售票员代客支付',DATEADD(HOUR,-3,@now));
    SET IDENTITY_INSERT dbo.payment_log OFF;

    /* 12. 改签记录：李静从海岛观光改到夜航专线 */
    SET IDENTITY_INSERT dbo.change_log ON;
    INSERT INTO dbo.change_log(id,order_id,old_schedule_id,new_schedule_id,old_seat_id,new_seat_id,
        price_diff,operator_id,change_time,reason) VALUES
    (5001,1013,104,105,
        (SELECT id FROM dbo.seat WHERE schedule_id=104 AND seat_no='A6'),
        (SELECT id FROM dbo.seat WHERE schedule_id=105 AND seat_no='A1'),
        -60,5,DATEADD(MINUTE,-90,@now),N'行程调整，改乘夜航');
    SET IDENTITY_INSERT dbo.change_log OFF;

    /* 13. 站内消息：班次取消 2 条 + 超时取消 1 条 */
    SET IDENTITY_INSERT dbo.notification ON;
    INSERT INTO dbo.notification(id,user_id,schedule_id,order_id,type,content,is_read,create_time) VALUES
    (6001,5,109,1008,N'班次取消',N'【跨海通勤】班次因故取消，票款 55.00 元已全额退回，预计 3 个工作日内到账。',0,DATEADD(HOUR,-3,@now)),
    (6002,6,109,1009,N'班次取消',N'【跨海通勤】班次因故取消，票款 55.00 元已全额退回，预计 3 个工作日内到账。',1,DATEADD(HOUR,-3,@now)),
    (6003,5,NULL,1010,N'订单取消',N'订单 FD20261129010 超过 5 分钟未支付，已自动取消，座位已释放。',0,DATEADD(MINUTE,-115,@now));
    SET IDENTITY_INSERT dbo.notification OFF;

    /* 14. 用户管理审计日志 */
    SET IDENTITY_INSERT dbo.user_admin_log ON;
    INSERT INTO dbo.user_admin_log(id,operator_id,target_user_id,action,detail,create_time) VALUES
    (7001,1,2,N'新增',N'新增售票员账号 seller1',DATEADD(DAY,-100,@now)),
    (7002,1,6,N'编辑',N'更新乘客账号资料与手机号',DATEADD(DAY,-20,@now)),
    (7003,1,3,N'重置密码',N'重置售票员 seller2 的登录密码',DATEADD(DAY,-15,@now)),
    (7004,1,7,N'禁用',N'乘客账号离职停用',DATEADD(DAY,-3,@now));
    SET IDENTITY_INSERT dbo.user_admin_log OFF;

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH
GO

PRINT N'演示数据已重建：7 个账号、5 条航线、5 艘船、10 个班次、16 张订单、19 张船票。';
GO

SELECT N'用户' AS item, COUNT(*) AS total FROM dbo.[user]
UNION ALL SELECT N'航线', COUNT(*) FROM dbo.route
UNION ALL SELECT N'船舶', COUNT(*) FROM dbo.ship
UNION ALL SELECT N'班次', COUNT(*) FROM dbo.schedule
UNION ALL SELECT N'座位', COUNT(*) FROM dbo.seat
UNION ALL SELECT N'订单', COUNT(*) FROM dbo.[order]
UNION ALL SELECT N'船票', COUNT(*) FROM dbo.ticket
UNION ALL SELECT N'检票记录', COUNT(*) FROM dbo.check_in
UNION ALL SELECT N'资金流水', COUNT(*) FROM dbo.payment_log
UNION ALL SELECT N'改签记录', COUNT(*) FROM dbo.change_log
UNION ALL SELECT N'站内消息', COUNT(*) FROM dbo.notification
UNION ALL SELECT N'审计日志', COUNT(*) FROM dbo.user_admin_log;
GO
