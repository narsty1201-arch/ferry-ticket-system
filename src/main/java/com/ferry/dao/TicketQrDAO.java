package com.ferry.dao;

import com.ferry.util.DBUtil;
import com.ferry.util.QrPayload;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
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
