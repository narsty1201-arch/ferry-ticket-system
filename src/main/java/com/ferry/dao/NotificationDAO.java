package com.ferry.dao;

import com.ferry.entity.Notification;
import com.ferry.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 站内通知：取消班次时写入，乘客在消息页查看。 */
public class NotificationDAO {

    /**
     * 在取消班次事务内，为受影响且已关联乘客账号的订单写入通知。
     * 必须在订单状态被改为已退票/已取消之前调用，才能区分待支付与已支付。
     */
    public void insertScheduleCancelled(Connection conn, int scheduleId) throws SQLException {
        String sql = "INSERT INTO notification(user_id,schedule_id,order_id,type,content) "
                   + "SELECT o.passenger_id, o.schedule_id, o.id, N'班次取消', "
                   + "CASE WHEN o.status=N'待支付' "
                   + "  THEN N'您预订的班次 ' + r.route_name + N'（' "
                   + "       + CONVERT(varchar(16), s.depart_time, 120) "
                   + "       + N'）已取消，订单 ' + o.order_no "
                   + "       + N' 已取消，座位已释放。' "
                   + "  ELSE N'您购买的班次 ' + r.route_name + N'（' "
                   + "       + CONVERT(varchar(16), s.depart_time, 120) "
                   + "       + N'）已取消，订单 ' + o.order_no "
                   + "       + N' 已全额退款，预计 3 个工作日内到账。' END "
                   + "FROM [order] o WITH (UPDLOCK, HOLDLOCK) "
                   + "JOIN schedule s ON s.id=o.schedule_id "
                   + "JOIN route r ON r.id=s.route_id "
                   + "WHERE o.schedule_id=? AND o.passenger_id IS NOT NULL "
                   + "AND o.status IN (N'待支付',N'已支付',N'已检票')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            ps.executeUpdate();
        }
    }

    public int countForUser(int userId) {
        String sql = "SELECT COUNT(*) FROM notification WHERE user_id=?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    public List<Notification> findForUser(int userId, int page, int pageSize) {
        List<Notification> list = new ArrayList<Notification>();
        String sql = "SELECT id,user_id,schedule_id,order_id,type,content,is_read,create_time "
                   + "FROM notification WHERE user_id=? "
                   + "ORDER BY create_time DESC, id DESC "
                   + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, Math.max(0, page - 1) * Math.max(1, pageSize));
            ps.setInt(3, Math.max(1, pageSize));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public int countUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM notification WHERE user_id=? AND is_read=0";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    public int markAllRead(int userId) throws SQLException {
        String sql = "UPDATE notification SET is_read=1 WHERE user_id=? AND is_read=0";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    private Notification map(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getInt("id"));
        n.setUserId(rs.getInt("user_id"));
        Object scheduleId = rs.getObject("schedule_id");
        n.setScheduleId(scheduleId == null ? null : ((Number) scheduleId).intValue());
        Object orderId = rs.getObject("order_id");
        n.setOrderId(orderId == null ? null : ((Number) orderId).intValue());
        n.setType(rs.getString("type"));
        n.setContent(rs.getString("content"));
        n.setRead(rs.getBoolean("is_read"));
        n.setCreateTime(rs.getTimestamp("create_time"));
        return n;
    }
}
