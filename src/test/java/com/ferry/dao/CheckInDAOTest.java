package com.ferry.dao;

import com.ferry.util.DBUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 检票记录/统计的筛选、分页、本人隔离与身份证脱敏。 */
public class CheckInDAOTest {

    private static final AtomicLong SEQUENCE = new AtomicLong();

    private final CheckInDAO dao = new CheckInDAO();

    private String tag;
    private int sellerId;
    private int otherSellerId;
    private int passengerId;
    private int routeId;
    private int shipId;
    private int scheduleId;
    private int seatId;
    private int orderId;
    private int ticketId;

    @Before
    public void setUp() throws Exception {
        tag = "CI" + Long.toString(System.currentTimeMillis(), 36)
                + SEQUENCE.incrementAndGet();
        try (Connection conn = DBUtil.getConnection()) {
            sellerId = insertUser(conn, "seller", tag + "_seller");
            otherSellerId = insertUser(conn, "seller", tag + "_other");
            passengerId = insertUser(conn, "passenger", tag + "_passenger");
            routeId = insert(conn, "INSERT INTO route"
                    + "(route_name,start_port,end_port,duration_min,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,60,'active',0)",
                    "检票航线-" + tag, "检票起点-" + tag, "检票终点-" + tag);
            shipId = insert(conn, "INSERT INTO ship"
                    + "(ship_name,total_seats,ship_type,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,10,N'普通船','active',0)",
                    "检票船舶-" + tag);
            scheduleId = insert(conn, "INSERT INTO schedule"
                    + "(route_id,ship_id,depart_time,arrive_time,price,total_seats,"
                    + "sold_seats,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,?,100.00,10,1,N'已完成',0)",
                    routeId, shipId, hoursFromNow(24), hoursFromNow(25));
            seatId = insert(conn, "INSERT INTO seat(schedule_id,seat_no,seat_status) "
                    + "OUTPUT INSERTED.id VALUES (?,?,N'已售')", scheduleId, "A1");
            orderId = insert(conn, "INSERT INTO [order]"
                    + "(order_no,schedule_id,passenger_id,seller_id,total_amount,status,pay_time) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,?,100.00,N'已检票',GETDATE())",
                    tag + "-ORDER", scheduleId, passengerId, sellerId);
            ticketId = insert(conn, "INSERT INTO ticket"
                    + "(order_id,schedule_id,seat_id,passenger_name,id_card,passenger_phone,"
                    + "price,status,qr_code) OUTPUT INSERTED.id "
                    + "VALUES (?,?,?,?,?,?,100.00,N'已检票',?)",
                    orderId, scheduleId, seatId, "检票乘客-" + tag,
                    "110101199001011234", "13812345678", tag + "-QR");
            insertCheckIn(conn, sellerId, "成功", null, hoursFromNow(0));
            insertCheckIn(conn, otherSellerId, "失败", "测试失败原因", hoursFromNow(0));
        }
    }

    @After
    public void tearDown() throws Exception {
        try (Connection conn = DBUtil.getConnection()) {
            if (ticketId > 0) execute(conn, "DELETE FROM check_in WHERE ticket_id=?", ticketId);
            if (orderId > 0) execute(conn, "DELETE FROM ticket WHERE order_id=?", orderId);
            if (orderId > 0) execute(conn, "DELETE FROM [order] WHERE id=?", orderId);
            if (seatId > 0) execute(conn, "DELETE FROM seat WHERE id=?", seatId);
            if (scheduleId > 0) execute(conn, "DELETE FROM schedule WHERE id=?", scheduleId);
            if (shipId > 0) execute(conn, "DELETE FROM ship WHERE id=?", shipId);
            if (routeId > 0) execute(conn, "DELETE FROM route WHERE id=?", routeId);
            execute(conn, "DELETE FROM [user] WHERE username LIKE ?", tag + "%");
        }
    }

    @Test
    public void sellerOnlySeesOwnRecordsAndIdCardIsMasked() {
        assertEquals(2, dao.countCheckIns(null, tag, "all", null, null));
        assertEquals(1, dao.countCheckIns(sellerId, tag, "all", null, null));
        assertEquals(1, dao.countCheckIns(otherSellerId, tag, "all", null, null));
        assertEquals(1, dao.countCheckIns(null, tag, "成功", null, null));
        assertEquals(1, dao.countCheckIns(null, tag, "失败", null, null));

        List<Map<String, Object>> rows = dao.listCheckIns(null, tag, "all", null, null, 1, 15);
        assertEquals(2, rows.size());
        for (Map<String, Object> row : rows) {
            String masked = String.valueOf(row.get("id_card"));
            assertTrue("列表中的身份证应脱敏", masked.contains("********"));
            assertFalse("列表不应返回完整身份证", masked.contains("110101199001011234"));
            assertNotNull(row.get("ship_name"));
        }
    }

    @Test
    public void recordFiltersAndPagingApply() {
        assertEquals(2, dao.countCheckIns(null, tag + "-ORDER", "all", null, null));
        assertEquals(1, dao.countCheckIns(null, tag + "_other", "all", null, null));
        assertEquals(2, dao.countCheckIns(null, "检票航线-" + tag, "all", null, null));
        assertEquals(0, dao.countCheckIns(null, "不存在的关键字", "all", null, null));
        assertEquals(2, dao.countCheckIns(null, tag, "all",
                hoursFromNow(-1), hoursFromNow(1)));
        assertEquals(0, dao.countCheckIns(null, tag, "all",
                hoursFromNow(48), hoursFromNow(72)));

        List<Map<String, Object>> first = dao.listCheckIns(null, tag, "all", null, null, 1, 1);
        List<Map<String, Object>> second = dao.listCheckIns(null, tag, "all", null, null, 2, 1);
        assertEquals(1, first.size());
        assertEquals(1, second.size());
        Set<String> ids = new HashSet<String>();
        ids.add(String.valueOf(first.get(0).get("id")));
        ids.add(String.valueOf(second.get(0).get("id")));
        assertEquals("分页不应重复记录", 2, ids.size());
    }

    @Test
    public void statsFilterByRouteKeywordAndDepartureDateWithPaging() {
        assertEquals(1, dao.countCheckInStats(tag, null, null));
        assertEquals(1, dao.countCheckInStats("检票船舶-" + tag, null, null));
        assertEquals(1, dao.countCheckInStats(String.valueOf(scheduleId), null, null));
        assertEquals(0, dao.countCheckInStats("不存在的航线", null, null));
        assertEquals(1, dao.countCheckInStats(tag, hoursFromNow(-1), hoursFromNow(48)));
        assertEquals(0, dao.countCheckInStats(tag, hoursFromNow(48), hoursFromNow(72)));

        List<Map<String, Object>> rows = dao.listCheckInStats(tag, null, null, 1, 10);
        assertEquals(1, rows.size());
        assertEquals("1", String.valueOf(rows.get(0).get("sold")));
        assertEquals("1", String.valueOf(rows.get(0).get("checked")));
        assertEquals("100.0", String.valueOf(rows.get(0).get("rate")));
        assertEquals("检票船舶-" + tag, String.valueOf(rows.get(0).get("ship_name")));
    }

    @Test
    public void sellerStatsOnlyCountOwnOrders() {
        assertEquals(1, dao.countCheckInStats(tag, null, null, sellerId));
        assertEquals(0, dao.countCheckInStats(tag, null, null, otherSellerId));

        List<Map<String, Object>> own = dao.listCheckInStats(
                tag, null, null, 1, 10, sellerId);
        assertEquals(1, own.size());
        assertEquals("1", String.valueOf(own.get(0).get("sold")));
        assertEquals("1", String.valueOf(own.get(0).get("checked")));
        assertTrue(dao.listCheckInStats(tag, null, null, 1, 10, otherSellerId).isEmpty());
    }

    private void insertCheckIn(Connection conn, int operatorId, String status,
            String failReason, Timestamp time) throws SQLException {
        insert(conn, "INSERT INTO check_in(ticket_id,seller_id,check_time,status,fail_reason) "
                + "OUTPUT INSERTED.id VALUES (?,?,?,?,?)",
                ticketId, operatorId, time, status, failReason);
    }

    private int insertUser(Connection conn, String role, String username) throws SQLException {
        return insert(conn, "INSERT INTO [user]"
                + "(username,password,role,real_name,phone,status,fail_count) "
                + "OUTPUT INSERTED.id VALUES (?,?,?,?,?,'normal',0)",
                username, "test-password", role, username,
                String.format("137%08d", SEQUENCE.incrementAndGet() % 100000000L));
    }

    private int insert(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }

    private void execute(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof Integer) {
                ps.setInt(i + 1, (Integer) value);
            } else if (value instanceof Timestamp) {
                ps.setTimestamp(i + 1, (Timestamp) value);
            } else if (value == null) {
                ps.setNull(i + 1, java.sql.Types.VARCHAR);
            } else if (value instanceof BigDecimal) {
                ps.setBigDecimal(i + 1, (BigDecimal) value);
            } else {
                ps.setString(i + 1, String.valueOf(value));
            }
        }
    }

    private Timestamp hoursFromNow(int hours) {
        return new Timestamp(System.currentTimeMillis() + hours * 3600000L);
    }
}
