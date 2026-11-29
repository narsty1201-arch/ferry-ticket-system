package com.ferry.dao;

import com.ferry.util.DBUtil;
import com.ferry.util.QrPayload;
import com.ferry.util.TicketQrPolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** 按二维码票码定位船票与订单，供检票和二维码图片接口共用。 */
public class TicketQrDAO {

    /** 解析结果：检票只需要订单号和船票 ID；图片鉴权还需要订单所属乘客。 */
    public static final class Resolved {
        private final String orderNo;
        private final int ticketId;
        private final Integer orderUserId;

        Resolved(String orderNo, int ticketId, Integer orderUserId) {
            this.orderNo = orderNo;
            this.ticketId = ticketId;
            this.orderUserId = orderUserId;
        }

        public String getOrderNo() { return orderNo; }
        public int getTicketId() { return ticketId; }
        public Integer getOrderUserId() { return orderUserId; }
    }

    /** 二维码展示所需的票务状态与订单归属；不向页面暴露原始票码。 */
    public static final class TicketAccess {
        private final int ticketId;
        private final String orderNo;
        private final Integer orderUserId;
        private final Integer sellerId;
        private final String orderStatus;
        private final String ticketStatus;
        private final String scheduleStatus;
        private final String qrCode;
        private final Timestamp departTime;

        TicketAccess(int ticketId, String orderNo, Integer orderUserId, Integer sellerId,
                String orderStatus, String ticketStatus, String scheduleStatus,
                String qrCode, Timestamp departTime) {
            this.ticketId = ticketId;
            this.orderNo = orderNo;
            this.orderUserId = orderUserId;
            this.sellerId = sellerId;
            this.orderStatus = orderStatus;
            this.ticketStatus = ticketStatus;
            this.scheduleStatus = scheduleStatus;
            this.qrCode = qrCode;
            this.departTime = departTime;
        }

        public int getTicketId() { return ticketId; }
        public String getOrderNo() { return orderNo; }
        public Integer getOrderUserId() { return orderUserId; }
        public Integer getSellerId() { return sellerId; }
        public String getOrderStatus() { return orderStatus; }
        public String getTicketStatus() { return ticketStatus; }
        public String getScheduleStatus() { return scheduleStatus; }
        public String getQrCode() { return qrCode; }
        public Timestamp getDepartTime() { return departTime; }
    }

    public TicketAccess findTicketAccess(int ticketId) {
        if (ticketId <= 0) return null;
        String sql = "SELECT t.id AS ticket_id, t.status AS ticket_status, t.qr_code, "
                   + "o.order_no, o.passenger_id, o.seller_id, o.status AS order_status, "
                   + "s.depart_time, s.status AS schedule_status "
                   + "FROM ticket t "
                   + "JOIN [order] o ON o.id=t.order_id "
                   + "JOIN schedule s ON s.id=t.schedule_id "
                   + "WHERE t.id=?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Object passengerId = rs.getObject("passenger_id");
                Object sellerId = rs.getObject("seller_id");
                return new TicketAccess(
                        rs.getInt("ticket_id"),
                        rs.getString("order_no"),
                        passengerId == null ? null : ((Number) passengerId).intValue(),
                        sellerId == null ? null : ((Number) sellerId).intValue(),
                        rs.getString("order_status"),
                        rs.getString("ticket_status"),
                        rs.getString("schedule_status"),
                        rs.getString("qr_code"),
                        rs.getTimestamp("depart_time"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 乘客仅本人、售票员仅本人经办、管理员可查看；其他角色一律拒绝。 */
    public boolean canView(TicketAccess ticket, String role, int userId) {
        if (ticket == null || role == null) return false;
        if ("admin".equals(role)) return true;
        if ("passenger".equals(role)) {
            return ticket.getOrderUserId() != null && ticket.getOrderUserId().intValue() == userId;
        }
        if ("seller".equals(role)) {
            return ticket.getSellerId() != null && ticket.getSellerId().intValue() == userId;
        }
        return false;
    }

    /** 只有订单与船票均有效、班次未结束且未过检票关闭时间的船票才允许生成二维码。 */
    public boolean isQrAvailable(TicketAccess ticket) {
        return ticket != null
                && ticket.getOrderNo() != null
                && TicketQrPolicy.canShow(ticket.getOrderStatus(), ticket.getTicketStatus(),
                        ticket.getScheduleStatus(), ticket.getDepartTime(), new Date());
    }

    /** 解析票码并定位船票；票码无效或不存在时返回 null。 */
    public Resolved resolve(QrPayload payload) {
        if (payload == null) return null;
        if (payload.getKind() == QrPayload.Kind.TOKEN) {
            return findByToken(payload.getToken());
        }
        if (payload.getKind() == QrPayload.Kind.LEGACY_TICKET_ID) {
            return findByTicketId(payload.getOrderNo(), payload.getTicketId());
        }
        return findBySequence(payload.getOrderNo(), payload.getTicketSequence());
    }

    /** 新票码：直接按持久化令牌定位，令牌全局唯一。 */
    public Resolved findByToken(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        String sql = "SELECT TOP 1 t.id AS ticket_id, o.order_no, o.passenger_id "
                   + "FROM ticket t JOIN [order] o ON o.id=t.order_id "
                   + "WHERE t.qr_code=? ORDER BY t.id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 历史票码 FERRY-订单号-船票ID。 */
    private Resolved findByTicketId(String orderNo, int ticketId) {
        String sql = "SELECT t.id AS ticket_id, o.order_no, o.passenger_id "
                   + "FROM ticket t JOIN [order] o ON o.id=t.order_id "
                   + "WHERE t.id=? AND o.order_no=?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.setString(2, orderNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 历史票码 QR-订单号-序号：序号是订单内按船票 ID 升序的第几张。 */
    private Resolved findBySequence(String orderNo, int sequence) {
        if (sequence <= 0) return null;
        String sql = "SELECT t.id AS ticket_id, o.order_no, o.passenger_id "
                   + "FROM ticket t JOIN [order] o ON o.id=t.order_id "
                   + "WHERE o.order_no=? ORDER BY t.id";
        List<Resolved> list = new ArrayList<Resolved>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, orderNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
        return sequence <= list.size() ? list.get(sequence - 1) : null;
    }

    private Resolved map(ResultSet rs) throws SQLException {
        Object userId = rs.getObject("passenger_id");
        return new Resolved(rs.getString("order_no"), rs.getInt("ticket_id"),
                userId == null ? null : ((Number) userId).intValue());
    }
}
