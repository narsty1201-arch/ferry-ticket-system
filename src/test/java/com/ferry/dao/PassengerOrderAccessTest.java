package com.ferry.dao;

import com.ferry.entity.Order;
import com.ferry.entity.Ticket;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** 订单详情与二维码图片的归属、状态边界。 */
public class PassengerOrderAccessTest {
    private static final AtomicLong SEQUENCE = new AtomicLong();

    private final OrderDAO orderDAO = new OrderDAO();
    private final TicketQrDAO qrDAO = new TicketQrDAO();

    private String tag;
    private int passengerId;
    private int otherPassengerId;
    private int sellerId;
    private int otherSellerId;
    private int routeId;
    private int shipId;
    private int scheduleId;
    private int orderId;
    private int ticketId;

    @Before
    public void setUp() throws Exception {
        tag = "POA" + System.currentTimeMillis() + SEQUENCE.incrementAndGet();
        try (Connection conn = DBUtil.getConnection()) {
            passengerId = insertUser(conn, "passenger", tag + "_passenger");
            otherPassengerId = insertUser(conn, "passenger", tag + "_other_passenger");
            sellerId = insertUser(conn, "seller", tag + "_seller");
            otherSellerId = insertUser(conn, "seller", tag + "_other_seller");
            routeId = insert(conn, "INSERT INTO route"
                    + "(route_name,start_port,end_port,duration_min,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,120,'active',0)",
                    "权限测试航线-" + tag, "甲港", "乙港");
            shipId = insert(conn, "INSERT INTO ship"
                    + "(ship_name,total_seats,ship_type,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,20,N'普通船','active',0)",
                    "权限测试船-" + tag);
            scheduleId = insert(conn, "INSERT INTO schedule"
                    + "(route_id,ship_id,depart_time,arrive_time,price,total_seats,sold_seats,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,?,?,20,0,N'售票中',0)",
                    routeId, shipId, hoursFromNow(48), hoursFromNow(50),
                    new BigDecimal("88.00"));
            int seatId = insert(conn, "INSERT INTO seat(schedule_id,seat_no,seat_status) "
                    + "OUTPUT INSERTED.id VALUES (?,?,N'可售')", scheduleId, "A1");

            Order order = new Order();
            order.setScheduleId(scheduleId);
            order.setPassengerId(passengerId);
            order.setSellerId(sellerId);

            Ticket ticket = new Ticket();
            ticket.setSeatId(seatId);
            ticket.setPassengerName("权限测试乘客");
            ticket.setIdCard("990000000000000001");
            ticket.setPassengerPhone("13500000001");
            ticket.setPrice(new BigDecimal("88.00"));

            orderId = orderDAO.lockAndCreate(order, ticket);
            assertTrue("测试订单创建失败", orderId > 0);
            assertNull(orderDAO.pay(orderId));
            List<Ticket> tickets = orderDAO.findTicketsByOrderId(orderId);
            assertEquals(1, tickets.size());
            ticketId = tickets.get(0).getId();
        }
    }

    @After
    public void tearDown() throws Exception {
        try (Connection conn = DBUtil.getConnection()) {
            execute(conn, "DELETE FROM payment_log WHERE order_id=?", orderId);
            execute(conn, "DELETE FROM change_log WHERE order_id=?", orderId);
            execute(conn, "DELETE ci FROM check_in ci JOIN ticket t ON t.id=ci.ticket_id "
                    + "WHERE t.order_id=?", orderId);
            execute(conn, "DELETE FROM ticket WHERE order_id=?", orderId);
            execute(conn, "DELETE FROM [order] WHERE id=?", orderId);
            execute(conn, "DELETE FROM seat WHERE schedule_id=?", scheduleId);
            execute(conn, "DELETE FROM schedule WHERE id=?", scheduleId);
            execute(conn, "DELETE FROM ship WHERE id=?", shipId);
            execute(conn, "DELETE FROM route WHERE id=?", routeId);
            execute(conn, "DELETE FROM [user] WHERE id IN (?,?,?,?)",
                    passengerId, otherPassengerId, sellerId, otherSellerId);
        }
    }

    @Test
    public void passengerCanOnlyLoadOwnOrderDetail() {
        Order own = orderDAO.findByIdForPassenger(orderId, passengerId);
        assertNotNull(own);
        assertEquals(passengerId, own.getPassengerId().intValue());
        assertEquals("甲港", own.getStartPort());
        assertEquals("乙港", own.getEndPort());
        assertEquals(1, own.getTickets().size());

        assertNull("其他乘客不能通过订单 ID 读取详情",
                orderDAO.findByIdForPassenger(orderId, otherPassengerId));
    }

    @Test
    public void qrImageAccessFollowsOrderOwnershipAndRole() {
        TicketQrDAO.TicketAccess access = qrDAO.findTicketAccess(ticketId);
        assertNotNull(access);

        assertTrue(qrDAO.canView(access, "passenger", passengerId));
        assertFalse(qrDAO.canView(access, "passenger", otherPassengerId));
        assertTrue(qrDAO.canView(access, "seller", sellerId));
        assertFalse(qrDAO.canView(access, "seller", otherSellerId));
        assertTrue(qrDAO.canView(access, "admin", 0));
        assertFalse(qrDAO.canView(access, "unknown", passengerId));
        assertTrue(qrDAO.isQrAvailable(access));
    }

    @Test
    public void qrBecomesUnavailableAfterCheckInOrCheckInWindowCloses() throws Exception {
        try (Connection conn = DBUtil.getConnection()) {
            execute(conn, "UPDATE ticket SET status=N'已检票' WHERE id=?", ticketId);
        }
        assertFalse(qrDAO.isQrAvailable(qrDAO.findTicketAccess(ticketId)));

        try (Connection conn = DBUtil.getConnection()) {
            execute(conn, "UPDATE ticket SET status=N'已支付' WHERE id=?", ticketId);
            execute(conn, "UPDATE schedule SET depart_time=DATEADD(MINUTE,-1,GETDATE()), "
                    + "arrive_time=DATEADD(MINUTE,59,GETDATE()) WHERE id=?", scheduleId);
        }
        assertTrue("发船后 10 分钟宽限期内仍可出示二维码",
                qrDAO.isQrAvailable(qrDAO.findTicketAccess(ticketId)));

        try (Connection conn = DBUtil.getConnection()) {
            execute(conn, "UPDATE schedule SET depart_time=DATEADD(MINUTE,-11,GETDATE()), "
                    + "arrive_time=DATEADD(MINUTE,49,GETDATE()) WHERE id=?", scheduleId);
        }
        assertFalse("超过发船后 10 分钟，二维码失效",
                qrDAO.isQrAvailable(qrDAO.findTicketAccess(ticketId)));
    }

    private int insertUser(Connection conn, String role, String username) throws SQLException {
        return insert(conn, "INSERT INTO [user]"
                + "(username,password,role,real_name,phone,id_card,status,fail_count) "
                + "OUTPUT INSERTED.id VALUES (?,?,?,?,?,?,'normal',0)",
                username, "test-password", role, username, nextPhone(),
                "98" + String.format("%016d", SEQUENCE.incrementAndGet() % 10000000000000000L));
    }

    private int insert(Connection conn, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }

    private void execute(Connection conn, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        }
    }

    private String nextPhone() {
        return String.format("137%08d", SEQUENCE.incrementAndGet() % 100000000L);
    }

    private Timestamp hoursFromNow(int hours) {
        return new Timestamp(System.currentTimeMillis() + hours * 3600L * 1000L);
    }
}
