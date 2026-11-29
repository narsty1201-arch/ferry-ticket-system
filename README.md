# 轮渡码头客运管理系统

基于 `Servlet + JSP + DAO + SQL Server + Tomcat` 的轮渡售票课程项目，包含乘客、售票员和管理员三种角色。

## 功能

- 乘客：注册登录、查询班次、最多 5 人同订单选座购票、支付、退票、未截止班次改签、按状态/关键字分页查看本人订单、查看“我的船票”和标准二维码、查看个人资料。
- 售票员：代客售票（最多 5 人）、按状态/关键字分页查看本人经办订单、扫码或按订单/逐票检票、查看检票记录与统计，以及本人订单/净销售额/退款/检票量业绩。
- 管理员：航线、船舶、班次、订单管理；班次列表支持航线/状态/发船日期筛选与分页，支持按日期区间和每日时间批量排班；用户账号可新增、编辑、设置密码、启用/禁用并保留审计日志；支持日期/航线筛选的营收、上座率预警、退票原因和售票员业绩报表，并可导出 Excel。
- 业务规则：5 分钟锁座（页面实时倒计时）、待支付可取消并立即释放座位、超时禁止支付、发船后停止售票。
- 航线停用、逻辑删除或船舶停用后，已存在的班次不再接受新购票和改签；航线仍有班次记录时禁止删除。
- 退票规则：距发船 2 小时以上免费；不足 2 小时扣 20%；发船后不退。
- 改签规则：仅已支付未检票订单；原班次和目标班次均须在发船前至少 1 小时。
- 二维码规则：每张票生成独立随机票码（`FT1-` 前缀），只承载票务令牌，不含姓名、身份证、手机号；服务端离线渲染 PNG，扫码枪可直接读取。旧票码仍兼容。
- 检票规则：发船前 60 分钟开放，发船后 10 分钟关闭；成功检票每票唯一，失败尝试保留原因。
- 多票订单整单锁座、整单支付、整单取消/退票；`sold_seats` 按实际票数增减。
- 多票订单暂不提供单票改签，需整单退票后重新购买，避免座位/差价拆分不一致。
- 安全基线：所有写请求校验会话级 CSRF Token；登录成功后重建会话并轮换令牌；页面输出统一 HTML 转义；退出和后台状态变更只接受 POST。
- 响应安全头包含 `nosniff`、`SAMEORIGIN`、同源 Referrer 策略、受限权限策略和内容安全策略（CSP），默认只允许同源资源。
- 会话权限实时跟随账号状态：管理员禁用或重置密码后旧会话立即失效，角色变更后下次请求即按新角色跳转。
- 密码存储：新密码使用 PBKDF2（HMAC-SHA256，随机盐、12 万次迭代）；历史 MD5 账号在下次成功登录时自动升级，无需强制改密。

## 技术栈

- JDK 21
- Maven 3.8+
- Tomcat 9（项目使用 `javax.servlet`，不要直接换 Tomcat 10）
- SQL Server 2019/2022
- HikariCP 5.1（数据库连接池）
- ZXing 3.5.3（服务端离线生成二维码）
- JUnit 4.13.2

## 目录

```text
db/
  schema.sql                 建库、建表、索引、视图
  seed.sql                   演示账号、航线、船舶、班次、座位
  migrations/
    2026-11-27_business_fixes.sql  已有数据库的升级脚本
    2026-11-28_d_e_performance.sql D+E：可空 passenger_id、分页索引
    2026-11-28_fix_ticket_person_unique.sql P0：退票/取消后可重新购买同一班次
    2026-11-28_checkin_failure_log.sql 检票失败留痕与成功检票唯一索引
    2026-11-29_reporting_indexes.sql 报表日期/航线/检票业绩查询索引
    2026-11-29_user_admin_audit.sql 用户管理审计表
    2026-11-29_ticket_qr.sql 二维码票码回填与唯一索引
    2026-11-29_password_pbkdf2.sql 密码字段扩容（配合 PBKDF2）
    2026-11-29_schedule_batch_unique.sql 班次筛选唯一索引（支持取消后重新排班）
src/main/java/com/ferry/
  dao/                       数据访问与事务
  entity/                    实体
  filter/                    编码、登录鉴权、CSRF 与安全响应头
  servlet/                   控制器
  util/                      数据库、日期、导出、HTML 转义与 CSRF 工具
src/main/resources/
  db.properties.example      数据库配置模板
src/main/webapp/             JSP、CSS、WEB-INF
src/test/java/               集成测试
```

## 1. 初始化数据库

### 新环境

用 SSMS 或 sqlcmd 按顺序执行：

1. `db/schema.sql`
2. `db/seed.sql`

脚本默认创建/使用数据库 `FerryDB`。如果已经存在同名数据库，`schema.sql` 不会删除数据，但重复建表会报“对象已存在”，请改用下面的“已有数据库升级”。

### 已有 FerryDB

只执行一次：

```text
db/migrations/2026-11-27_business_fixes.sql
db/migrations/2026-11-28_d_e_performance.sql
db/migrations/2026-11-28_fix_ticket_person_unique.sql
db/migrations/2026-11-28_checkin_failure_log.sql
db/migrations/2026-11-29_reporting_indexes.sql
db/migrations/2026-11-29_user_admin_audit.sql
db/migrations/2026-11-29_ticket_qr.sql
db/migrations/2026-11-29_password_pbkdf2.sql
db/migrations/2026-11-29_schedule_batch_unique.sql
```

第二个脚本会把 `order.passenger_id` 改为可空，并按票面身份证把历史代客订单
确定性关联到已注册乘客；匹配不到时保留 `NULL`，表示“未注册乘客”。真实乘客
身份始终以 `ticket` 表的姓名、身份证、手机号为准。

第三个脚本把 `ticket` 的唯一约束改为只约束“待支付/已支付/已检票”的有效票，
使退票或取消待支付订单后可以重新购买同一班次。执行前请备份数据库；若库中已
存在同一证件同一班次的多条有效票，脚本会中止并提示人工处理，不会自动删除数据。

第四个脚本把 `check_in(ticket_id)` 的全量唯一约束改为“仅成功记录唯一”，
使同一张票的失败尝试可以保留多条审计记录。

第五个脚本为报表日期筛选、退票原因和售票员业绩查询增加覆盖索引，只新增索引，
不修改业务数据。

第六个脚本新增 `user_admin_log` 审计表，记录管理员新增、编辑、重置密码和
启用/禁用账号的操作人、目标账号、动作与时间。

第七个脚本为历史船票回填随机二维码票码，并建立票码唯一索引，只影响
`ticket.qr_code`，不改动订单和票面身份信息。旧二维码仍可检票，已打印的票不会失效。

第八个脚本把 `user.password` 扩到 255 个字符，为 PBKDF2 摘要留足空间。
旧 MD5 摘要不改写，登录成功时由应用自动升级。

第九个脚本把班次的 `(ship_id, depart_time)` 全量唯一约束改为只约束
`is_deleted=0` 的筛选唯一索引。这样取消的历史班次可以保留审计记录，同时
同一船舶同一时刻仍只能存在一个有效班次，并允许取消后重新排班。

## 2. 配置数据库连接

复制：

```text
src/main/resources/db.properties.example
```

为：

```text
src/main/resources/db.properties
```

填写本机 SQL Server 地址、账号和密码。`db.properties` 已被 `.gitignore` 排除，不要提交真实密码。

也可以用环境变量覆盖：

```text
FERRY_DB_URL
FERRY_DB_USER
FERRY_DB_PASSWORD
FERRY_DB_DRIVER
FERRY_DB_POOL_MAX
FERRY_DB_POOL_MIN
FERRY_DB_POOL_TIMEOUT
```

默认地址是 `localhost:1433`，数据库名 `FerryDB`。

连接池默认最大 10 个连接、最小空闲 2 个、获取连接超时 10 秒，可在
`db.properties` 中用 `db.pool.maxSize`、`db.pool.minIdle`、
`db.pool.connectionTimeoutMs` 调整。应用停止时由 `AppLifecycleListener` 关闭连接池。

## 3. 在 IDEA 中导入

1. 打开 `E:\Mycode\ferry-ticket-system`。
2. 让 IDEA 以 Maven 项目导入 `pom.xml`。
3. Project SDK 选择 JDK 21。
4. 右侧 Maven 面板点击刷新，等待依赖下载完成。
5. 确认 `src/main/resources/db.properties` 存在。

如果修改了 `DBUtil`、`db.properties` 或类路径资源，先执行 Maven 刷新/重新构建，再启动 Tomcat。否则 Smart Tomcat 可能继续使用旧的 `target/classes`。

## 4. 使用 Smart Tomcat 启动

1. 安装 IDEA 的 Smart Tomcat 插件。
2. `Run -> Edit Configurations -> + -> Smart Tomcat`。
3. Tomcat Server 选择本机 Tomcat 9 目录。
4. Deployment 选择项目模块 `ferry-ticket-system`，部署目录选 `src/main/webapp`。
5. Context path 填 `/ferry`，端口填 `8080`。
6. VM options 建议加：

```text
-Dfile.encoding=UTF-8
```

7. 启动后访问：

```text
http://localhost:8080/ferry/
```

演示账号（密码均为 `123456`）：

```text
管理员：admin
售票员：seller1
乘客：pass1
```

## 5. 运行测试

测试会连接本机 `FerryDB`，运行前先启动 SQL Server 并导入演示数据。

命令行：

```text
mvn test
```

也可以在 IDEA 中分别运行 `src/test/java/com/ferry/dao/` 下的集成测试：

- `OrderDAOTest`：改签流程。
- `OrderPaymentAndCancelTest`：支付、退票、取消班次、乘客订单分页与筛选。
- `ScheduleDAOTest`：班次编辑、到达时间、容量与座位扩容；批量创建整批事务；
  任一班次冲突时全部回滚；取消后同一船舶同一时刻可重新排班；后台筛选与分页。
- `StatDAOTest`：净收入统计与按航线已售数。
- `DateRangeTest`：日期筛选的半开区间与非法区间校验。
- `UserDAOTest`：管理员账号新增、编辑、密码重置、状态变更和审计事务。
- `PassengerLinkAndPagingTest`：未注册乘客存 `NULL`、身份证大小写匹配、管理员/售票员分页边界与本人订单隔离。
- `OrderMultiTicketTest`：多票订单整单支付/退票/检票、二维码票码唯一与历史票码兼容、
  改签目标只返回未来班次的可售座位；航线停用后禁止新购票、改签和删除航线。
- `SeatConcurrencyTest`：12 个乘客并发抢同一座位，只允许 1 单成功；取消后座位可再次锁定。
- `QrPayloadTest`、`QrCodeUtilTest`：票码格式解析、PNG 渲染与标准解码器回读。
- `PasswordUtilTest`：PBKDF2 加盐、旧 MD5 兼容与损坏摘要容错。
- `XlsxWriterTest`：多工作表、XML 转义、中文工作表名和导出时间格式。
- `CsrfUtilTest`：令牌生成、稳定性、轮换、参数/请求头校验。
- `AuthFilterTest`：禁用账号与密码重置后的旧会话失效、管理员被降级后按新角色跳转。
- `SecurityHeadersFilterTest`：安全响应头与 CSP 是否完整输出。
- `ParamUtilTest`：缺失/空白表单参数统一转为空字符串，身份证大写规范化。
- `HtmlUtilTest`：HTML 文本与属性输出转义。

## 订单乘客关联规则

- 乘客本人购票：`order.passenger_id` 写当前登录乘客的 `user.id`。
- 售票员代客购票：按票面身份证匹配 `role='passenger'` 的注册账号；
  找到则写该账号 ID，找不到写 `NULL`。
- `order.seller_id` 始终表示经办售票员，与乘客账号无关。
- 新密码统一使用 PBKDF2（HMAC-SHA256，随机盐、12 万次迭代）；历史 MD5 摘要
  只用于兼容旧账号，在下次成功登录时自动升级。

## 页面访问与分页

- 业务 JSP 仍位于 `src/main/webapp/{admin,seller,passenger}`，但 `AuthFilter`
  会拒绝浏览器直接请求这些目录下的 `.jsp`；页面只能由 Servlet 转发进入。
  首页和班次页分别走 `/admin/home`、`/seller/home`、`/passenger/home`、
  `/passenger/schedules`。
- 管理员订单、管理员用户、管理员班次、检票记录、售票员订单和乘客订单使用 SQL Server
  `OFFSET ... ROWS FETCH NEXT ... ROWS ONLY` 分页，默认每页 10 / 10 / 15 / 15 / 10 / 10 条；
  售票员订单只统计本人经办数据，乘客订单只统计本人下单数据，均支持状态和关键字筛选。
- 乘客班次页和售票台支持按出发港、到达港和出发日期筛选；筛选条件在 SQL 中执行，
  空条件表示不限制，日期按自然日的半开区间比较。
- 订单列表的资金流水和改签记录改为按订单 ID 批量查询，不再逐单查询。
- 订单列表按订单聚合座位号和乘客姓名，不再因 `ticket` 联表产生重复订单行。
- 管理员报表支持开始/结束日期（结束日含当天）和航线筛选；营收按订单创建时间、
  上座率按发船时间、退票原因按退款时间、检票业绩按检票时间统计。
- 报表成交订单只统计已支付/已检票/已完成/已退票，待支付和已取消订单不再放大
  航线订单数；已检票订单同时包含“已完成”。
- 未来 24 小时内上座率低于 30% 标为“紧急”，48 小时内低于 60% 标为“关注”；
  已发船班次不触发预警。
- 售票员“我的业绩”只展示当前账号数据，包含成交订单、有效船票、净销售额、
  退款金额/单数、本人成功检票数和平均单额。
- 管理员用户管理支持新增/编辑，乘客账号强制填写有效身份证；编辑页可显式设置
  新密码并解除失败锁定，不再使用固定默认密码。
- 账号资料变更与审计日志在同一数据库事务内提交；禁止管理员禁用或降级自身，
  也禁止禁用/降级最后一个可用管理员。
- 管理员订单、经营报表和售票员“我的业绩”支持导出 `.xlsx`。经营报表包含导出
  说明、核心指标、航线统计、班次上座率、售票员业绩、退票原因和订单状态；
  订单导出包含订单与船票两个明细表，身份证和手机号按脱敏规则输出。
- Excel 导出沿用当前筛选条件，非法日期或航线参数返回 HTTP 400，不静默导出
  错误口径的数据。导出文件使用内联字符串写入，不把用户输入当作 Excel 公式。
- 管理员可按开始日期、结束日期和每日发船时间批量生成班次，单次最多 31 天、
  每天 12 个时间、合计 120 个班次。整批共用一个数据库事务，任一班次冲突或
  座位超容量时全部回滚，不会留下半批班次和座位。
- 管理员班次列表可按航线、状态和发船日期区间筛选；日期按结束日次日 00:00
  的半开区间查询，分页与筛选条件保持一致。
- 乘客/售票员订单页的改签目标改为一次联表查询全部未来可售座位，不再按班次
  逐个查询，避免批量排班后产生 N+1 查询。
- 售票员订单页按当前页最早的可改签发船时间裁剪候选座位查询范围，订单较多时
  不再加载整库未来座位。
- 购票、选座页和改签事务都会校验航线/船舶仍启用且未删除，不能通过直接拼接
  班次 ID 绕过列表过滤；有班次记录的航线禁止逻辑删除，只能先停用。
- 所有 POST 表单都必须携带 `_csrf` 隐藏字段；缺失或不匹配时直接返回 HTTP 403。
  登录成功会重建 Session 并轮换令牌，防止会话固定和登录前后的令牌复用。
- 航线删除/启停、船舶删除、班次状态切换/取消和退出登录均改为 POST，不再通过
  GET 链接修改服务端状态；普通 GET 只负责查询和页面展示。
- JSP 输出数据库中的姓名、航线、订单号、退款原因、备注和请求消息时统一转义；
  内联 JavaScript 不再直接拼接用户数据，而通过 `data-*` 属性读取并由 DOM API 写入。
- 所有响应增加 `nosniff`、`SAMEORIGIN`、`Referrer-Policy` 和受限权限策略等安全头。
- 增加 CSP，限制脚本、样式、图片和表单只使用同源资源；内联样式/脚本仅为兼容现有 JSP 而放行。
- 乘客“我的船票”只展示当前账号名下已支付/已检票的船票，并显示服务端生成的
  标准二维码；售票员可用扫码枪读取，实际检票仍由服务端校验票码和票状态。
- 已截止班次只保留退票入口；未截止班次可换座或按更晚班次改签。
- 原 `dbtest.jsp` 已删除，避免公网暴露数据库连通性测试和异常堆栈。

## 常见问题

### 控制台中文乱码

在 Smart Tomcat 的 VM options 加 `-Dfile.encoding=UTF-8`，并确认 IDEA 的 File Encodings 使用 UTF-8。

### 登录失败

先确认 `db.properties` 的账号密码正确，再确认 `FerryDB` 中已执行 `seed.sql`。数据库中的演示密码是 MD5 存储的 `123456`。

### SQL Server 报 SSL/证书错误

连接串保留：

```text
encrypt=true;trustServerCertificate=true;
```

本机开发使用自签名证书时这是必要的；生产环境应换成受信任证书。

### 改了 DBUtil 但运行仍是旧代码

执行 Maven 刷新/重新构建，确认 `target/classes/com/ferry/util/DBUtil.class` 已更新；Smart Tomcat 不会自动识别所有源码资源变化。

## 当前优化范围

本轮已完成：

- 新增建库、演示数据和已有库迁移脚本。
- 数据库密码从源码移到本地配置。
- 支付失败不再显示“支付成功”。
- 退票、改签增加订单行锁和状态条件更新。
- 取消班次只允许发船前操作，并完整处理待支付、已支付、已检票订单。
- 班次编辑重新计算到达时间，校验容量和时间冲突。
- 统计报表改为净收入口径，修复按航线重复计算已售座位。
- 引入 HikariCP 连接池，应用关闭时释放连接。
- 订单 `passenger_id` 改为可空，支持“未注册乘客”的代客购票。
- 管理员订单/用户、检票记录分页；订单页资金流水/改签记录改为批量查询。
- 下线 `dbtest.jsp`，业务 JSP 禁止浏览器直接访问。
- 经营报表、管理员订单和售票员业绩支持按当前筛选条件导出多工作表 Excel。
- 管理员支持日期区间 × 每日时间的批量排班，整批事务回滚；取消班次后可重新
  排同一船舶同一时刻。
- 管理员班次列表增加航线/状态/发船日期筛选和分页，便于批量排班后的运营检索。
- 订单页改签目标改为单次 SQL 联表加载，消除按班次逐次查询的 N+1 开销。
- 售票员订单列表增加分页、状态筛选和订单号/乘客关键字检索，并只查询本人经办订单。
- 乘客订单列表增加分页、状态筛选和订单号/航线/船舶/乘船人关键字检索，并只查询本人订单。
- 修复航线停用/删除后直接访问班次地址仍可下单或改签的问题，并为航线删除增加
  在用班次校验。
- 受保护请求会重新读取账号状态与角色，禁用/降级不再要等旧会话自然过期。
- 管理员重置密码或本人修改密码后，其他旧会话立即失效；本人修改密码时刷新当前会话，避免自己也被踢出。
- 改签事务按“先班次、后座位”加锁，与购票事务保持相同顺序，降低并发抢座时的死锁概率。
- 登录、注册、个人资料、航线和船舶表单统一通过参数工具读取，缺失字段不再触发空指针 500。
- 完成 CSRF Token、会话固定防护、状态变更 POST 化、JSP 输出转义和安全响应头。

仍未包含（后续可选）：

- JSP 全面迁移到 JSTL/EL。
- 生产部署所需的 HTTPS、反向代理、数据库备份与监控告警。
