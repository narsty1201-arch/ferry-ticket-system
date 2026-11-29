package com.ferry.dao;

import com.ferry.util.DBUtil;
import com.ferry.util.RememberMeUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;

/** 记住登录令牌：数据库仅保存令牌摘要和签发时的密码摘要。 */
public class RememberTokenDAO {
    public static final int MAX_AGE_DAYS = RememberMeUtil.MAX_AGE_DAYS;
    public static final int MAX_TOKENS_PER_USER = 10;

    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 签发新令牌并返回仅发送给浏览器的明文令牌。 */
    public String issue(int userId, String passwordHash) throws SQLException {
        if (userId <= 0 || passwordHash == null || passwordHash.isEmpty()) {
            throw new SQLException("签发记住登录令牌的参数不合法");
        }
        String rawToken = newToken();
        String tokenHash = hash(rawToken);

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            deleteExpired(conn);
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM dbo.remember_token WHERE user_id=? AND id NOT IN "
                  + "(SELECT TOP " + (MAX_TOKENS_PER_USER - 1)
                  + " id FROM dbo.remember_token WHERE user_id=? "
                  + "ORDER BY create_time DESC, id DESC)")) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO dbo.remember_token"
                  + "(user_id,token_hash,password_hash,expires_at) "
                  + "VALUES (?,?,?,DATEADD(DAY,?,GETDATE()))")) {
                ps.setInt(1, userId);
                ps.setString(2, tokenHash);
                ps.setString(3, passwordHash);
                ps.setInt(4, MAX_AGE_DAYS);
                ps.executeUpdate();
            }
            conn.commit();
            return rawToken;
        } catch (SQLException e) {
            if (conn != null) conn.rollback();
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                DBUtil.close(conn);
            }
        }
    }

    /** 查询未过期令牌；命中后更新最近使用时间。 */
    public TokenOwner find(String rawToken) throws SQLException {
        if (!validToken(rawToken)) return null;
        String tokenHash = hash(rawToken);
        try (Connection conn = DBUtil.getConnection()) {
            TokenOwner owner = null;
            long tokenId = 0;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT TOP 1 id, user_id, password_hash FROM dbo.remember_token "
                  + "WHERE token_hash=? AND expires_at>GETDATE()")) {
                ps.setString(1, tokenHash);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tokenId = rs.getLong("id");
                        owner = new TokenOwner(rs.getInt("user_id"), rs.getString("password_hash"));
                    }
                }
            }
            if (owner != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE dbo.remember_token SET last_used_time=GETDATE() WHERE id=?")) {
                    ps.setLong(1, tokenId);
                    ps.executeUpdate();
                }
            }
            return owner;
        }
    }

    /** 注销当前浏览器令牌；失败不阻止退出流程。 */
    public void revoke(String rawToken) {
        if (!validToken(rawToken)) return;
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM dbo.remember_token WHERE token_hash=?")) {
            ps.setString(1, hash(rawToken));
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /** 清理某用户全部令牌，供后续改密或强制下线场景使用。 */
    public void revokeAll(int userId) {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM dbo.remember_token WHERE user_id=?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void deleteExpired(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM dbo.remember_token WHERE expires_at<=GETDATE()")) {
            ps.executeUpdate();
        }
    }

    private String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private boolean validToken(String token) {
        return token != null && token.length() >= 20 && token.length() <= 128;
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte value : bytes) {
                hex.append(String.format("%02x", value & 0xff));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("无法计算记住登录令牌摘要", e);
        }
    }

    /** 令牌归属及签发时的密码摘要。 */
    public static final class TokenOwner {
        private final int userId;
        private final String passwordHash;

        public TokenOwner(int userId, String passwordHash) {
            this.userId = userId;
            this.passwordHash = passwordHash;
        }

        public int getUserId() { return userId; }
        public String getPasswordHash() { return passwordHash; }
    }
}
