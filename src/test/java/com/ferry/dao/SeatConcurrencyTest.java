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
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 锁座并发验证：12 个不同乘客同时抢同一个座位，只能有一个成功。
 * 这是“防超卖”最直接的证据，失败者应得到 -1（座位已被占），而不是生成订单。
 */
public class SeatConcurrencyTest {

    private static final int BUYERS = 12;
    private static final AtomicLong SEQUENCE = new AtomicLong(2000);

    private final OrderDAO orderDAO = new OrderDAO();

    private String tag;
    private int routeId;
    private int shipId;
    private int scheduleId;
    private int seatId;
    private final List<Integer> passengerIds = new ArrayList<Integer>();
    private final List<String> idCards = new ArrayList<String>();

    @Before
    public void setUp() throws Exception {
        tag = "SCT" + System.currentTimeMillis() + SEQUENCE.incrementAndGet();
        try (Connection conn = DBUtil.getConnection()) {
            routeId = insert(conn, "INSERT INTO route"
                    + "(route_name,start_port,end_port,duration_min,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,120,'active',0)",
                    "并发航线-" + tag, "C港", "D港");
            shipId = insert(conn, "INSERT INTO ship"
                    + "(ship_name,total_seats,ship_type,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,20,N'普通船','active',0)",
                    "并发船-" + tag);
            scheduleId = insert(conn, "INSERT INTO schedule"
                    + "(route_id,ship_id,depart_time,arrive_time,price,total_seats,sold_seats,status,is_deleted) "
                    + "OUTPUT INSERTED.id VALUES (?,?,?,?,?,20,0,N'售票中',0)",
                    routeId, shipId, hoursFromNow(48), hoursFromNow(50), new BigDecimal("50.00"));
            seatId = insert(conn, "INSERT INTO seat(schedule_id,seat_no,seat_status) "
                    + "OUTPUT INSERTED.id VALUES (?,N'A1',N'可售')", scheduleId);

            for (int i = 0; i < BUYERS; i++) {
                long seq = SEQUENCE.incrementAndGet();
                String idCard = idCard(seq);
                idCards.add(idCard);
                passengerIds.add(insert(conn, "INSERT INTO [user]"
                        + "(username,password,role,real_name,phone,id_card,status,fail_count) "
                        + "OUTPUT INSERTED.id VALUES (?,?,'passenger',?,?,?,'normal',0)",
                        tag + "-" + i, "test-password", "并发乘客" + i,
                        "139" + String.format("%08d", seq % 100000000L), idCard));
            }
        }
    }

    @After
    public void tearDown() throws Exception {
        try (Connection conn = DBUtil.getConnection()) {
            execute(conn, "DELETE ci FROM check_in ci JOIN ticket t ON t.id=ci.ticket_id "
                    + "WHERE t.schedule_id=?", scheduleId);
            execute(conn, "DELETE FROM ticket WHERE schedule_id=?", scheduleId);
            execute(conn, "DELETE FROM [order] WHERE schedule_id=?", scheduleId);
            execute(conn, "DELETE FROM seat WHERE schedule_id=?", scheduleId);
            execute(conn, "DELETE FROM schedule WHERE id=?", scheduleId);
            for (int id : passengerIds) execute(conn, "DELETE FROM [user] WHERE id=?", id);
            execute(conn, "DELETE FROM ship WHERE id=?", shipId);
            execute(conn, "DELETE FROM route WHERE id=?", routeId);
        }
    }

    @Test
    public void onlyOneConcurrentBuyerCanLockTheSameSeat() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(BUYERS);
        CountDownLatch ready = new CountDownLatch(BUYERS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<Future<Integer>>();

        for (int i = 0; i < BUYERS; i++) {
            final int index = i;
            results.add(pool.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) return -99;
                return tryLock(index);
            }));
        }

        assertTrue("并发线程未全部就绪", ready.await(15, TimeUnit.SECONDS));
        start.countDown();

        int success = 0;
        int seatRejected = 0;
        int winnerOrderId = -1;
        try {
            for (Future<Integer> future : results) {
                int result = future.get(40, TimeUnit.SECONDS);
                if (result > 0) {
                    success++;
                    winnerOrderId = result;
                } else if (result == -1) {
                    seatRejected++;
                }
            }
        } finally {
            pool.shutdownNow();
        }

        assertEquals("同一座位只能有一个订单成功", 1, success);
        assertEquals("其余请求都应被座位锁拒绝", BUYERS - 1, seatRejected);
        assertEquals("锁定", seatStatus());
        assertEquals(1, queryInt("SELECT COUNT(*) FROM [order] WHERE schedule_id=?", scheduleId));
        assertEquals(1, queryInt("SELECT COUNT(*) FROM ticket WHERE schedule_id=?", scheduleId));
        assertEquals("锁座不应增加已售数", 0,
                queryInt("SELECT sold_seats FROM schedule WHERE id=?", scheduleId));

        assertNull(orderDAO.cancelPending(winnerOrderId));
        assertEquals("取消待支付订单后座位应释放", "可售", seatStatus());

        int afterRelease = tryLock(0);
        assertTrue("释放后的座位应能再次锁定，实际返回 " + afterRelease, afterRelease > 0);
        assertEquals("锁定", seatStatus());
    }

    private int tryLock(int buyerIndex) throws Exception {
        Order order = new Order();
        order.setScheduleId(scheduleId);
        order.setPassengerId(passengerIds.get(buyerIndex));

        Ticket ticket = new Ticket();
        ticket.setSeatId(seatId);
        ticket.setPassengerName("并发乘客" + buyerIndex);
        ticket.setIdCard(idCards.get(buyerIndex));
        ticket.setPassengerPhone("139" + String.format("%08d", buyerIndex + 1));
        ticket.setPrice(new BigDecimal("50.00"));

        List<Ticket> tickets = new ArrayList<Ticket>();
        tickets.add(ticket);
        return orderDAO.lockAndCreate(order, tickets);
    }

    private String seatStatus() throws Exception {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT seat_status FROM seat WHERE id=?")) {
            ps.setInt(1, seatId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        }
    }

    private int queryInt(String sql, Object... params) throws Exception {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static int insert(Connection conn, String sql, Object... params) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void execute(Connection conn, String sql, Object... params) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws Exception {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof Integer) ps.setInt(i + 1, (Integer) value);
            else if (value instanceof String) ps.setString(i + 1, (String) value);
            else if (value instanceof BigDecimal) ps.setBigDecimal(i + 1, (BigDecimal) value);
            else if (value instanceof Timestamp) ps.setTimestamp(i + 1, (Timestamp) value);
            else ps.setObject(i + 1, value);
        }
    }

    private static Timestamp hoursFromNow(int hours) {
        return new Timestamp(System.currentTimeMillis() + hours * 3600L * 1000L);
    }

    private static String idCard(long seq) {
        return "32068119900101" + String.format("%04d", seq % 10000);
    }
}
