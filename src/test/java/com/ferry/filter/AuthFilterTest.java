package com.ferry.filter;

import com.ferry.dao.RememberTokenDAO;
import com.ferry.entity.User;
import com.ferry.util.DBUtil;
import com.ferry.util.RememberMeUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.servlet.FilterChain;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** 登录会话必须跟随账号最新状态，禁用/降级后不能继续使用旧权限。 */
public class AuthFilterTest {

    private static final AtomicLong SEQUENCE = new AtomicLong(9000);

    private final AuthFilter filter = new AuthFilter();

    private String tag;
    private int userId;

    @Before
    public void setUp() throws Exception {
        tag = "AF" + System.currentTimeMillis() + SEQUENCE.incrementAndGet();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO [user]"
                   + "(username,password,role,real_name,phone,status,fail_count) "
                   + "OUTPUT INSERTED.id VALUES (?,?,?,?,?,'normal',0)")) {
            ps.setString(1, tag);
            ps.setString(2, "test-password");
            ps.setString(3, "admin");
            ps.setString(4, "会话测试管理员");
            ps.setString(5, "137" + String.format("%08d", SEQUENCE.get() % 100000000L));
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                userId = rs.getInt(1);
            }
        }
    }

    @After
    public void tearDown() throws Exception {
        if (userId <= 0) return;
        try (Connection conn = DBUtil.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM remember_token WHERE user_id=?")) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM [user] WHERE id=?")) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        }
    }

    @Test
    public void disabledAccountIsLoggedOutOnNextRequest() throws Exception {
        execute("UPDATE [user] SET status='disabled' WHERE id=?");
        Map<String, Object> attrs = new HashMap<String, Object>();
        attrs.put("loginUser", sessionUser("admin"));
        SessionState session = new SessionState(attrs);
        ResponseState response = new ResponseState();
        ChainState chain = new ChainState();

        filter.doFilter(request(session.proxy(), "/ferry/admin/home"), response.proxy(), chain.proxy());

        assertTrue(session.isInvalidated());
        assertFalse(chain.called);
        assertEquals("/ferry/login.jsp?reason=disabled", response.redirect);
    }

    @Test
    public void demotedAdminIsRedirectedAndSessionRoleIsRefreshed() throws Exception {
        execute("UPDATE [user] SET role='passenger' WHERE id=?");
        Map<String, Object> attrs = new HashMap<String, Object>();
        User stale = sessionUser("admin");
        attrs.put("loginUser", stale);
        SessionState session = new SessionState(attrs);
        ResponseState response = new ResponseState();
        ChainState chain = new ChainState();

        filter.doFilter(request(session.proxy(), "/ferry/admin/home"), response.proxy(), chain.proxy());

        assertFalse(session.isInvalidated());
        assertFalse(chain.called);
        assertEquals("/ferry/passenger/home", response.redirect);
        User refreshed = (User) attrs.get("loginUser");
        assertNotNull(refreshed);
        assertEquals("passenger", refreshed.getRole());
        assertEquals("passenger", attrs.get("role"));
    }

    @Test
    public void passwordResetInvalidatesExistingSession() throws Exception {
        execute("UPDATE [user] SET password='new-test-password' WHERE id=?");
        Map<String, Object> attrs = new HashMap<String, Object>();
        attrs.put("loginUser", sessionUser("admin"));
        SessionState session = new SessionState(attrs);
        ResponseState response = new ResponseState();
        ChainState chain = new ChainState();

        filter.doFilter(request(session.proxy(), "/ferry/admin/home"), response.proxy(), chain.proxy());

        assertTrue(session.isInvalidated());
        assertFalse(chain.called);
        assertEquals("/ferry/login.jsp?reason=password", response.redirect);
    }

    @Test
    public void rememberTokenIsStoredAsHashAndCanBeRevoked() throws Exception {
        RememberTokenDAO dao = new RememberTokenDAO();
        String token = dao.issue(userId, "test-password");
        assertNotNull(token);
        assertTrue(token.length() >= 20);

        RememberTokenDAO.TokenOwner owner = dao.find(token);
        assertNotNull(owner);
        assertEquals(userId, owner.getUserId());
        assertEquals("test-password", owner.getPasswordHash());
        assertEquals(0, queryInt(
                "SELECT COUNT(*) FROM remember_token WHERE token_hash=?", token));
        assertEquals(1, queryInt(
                "SELECT COUNT(*) FROM remember_token WHERE user_id=?", userId));

        dao.revoke(token);
        assertNull(dao.find(token));
    }

    @Test
    public void rememberCookieRecreatesSessionAfterTimeout() throws Exception {
        String token = new RememberTokenDAO().issue(userId, "test-password");
        RequestState request = new RequestState("/ferry/admin/home", token);
        ResponseState response = new ResponseState();
        ChainState chain = new ChainState();

        filter.doFilter(request.proxy(), response.proxy(), chain.proxy());

        assertTrue(chain.called);
        assertNull(response.redirect);
        Map<String, Object> attrs = request.sessionAttributes();
        assertNotNull(attrs);
        assertEquals("admin", attrs.get("role"));
        User login = (User) attrs.get("loginUser");
        assertNotNull(login);
        assertEquals(userId, login.getId());
    }

    @Test
    public void passwordChangeInvalidatesRememberCookie() throws Exception {
        String token = new RememberTokenDAO().issue(userId, "test-password");
        execute("UPDATE [user] SET password='changed-password' WHERE id=?");
        RequestState request = new RequestState("/ferry/admin/home", token);
        ResponseState response = new ResponseState();
        ChainState chain = new ChainState();

        filter.doFilter(request.proxy(), response.proxy(), chain.proxy());

        assertFalse(chain.called);
        assertEquals("/ferry/login.jsp", response.redirect);
        assertNull(new RememberTokenDAO().find(token));
    }

    private User sessionUser(String role) {
        User u = new User();
        u.setId(userId);
        u.setUsername(tag);
        u.setPassword("test-password");
        u.setRole(role);
        u.setStatus("normal");
        u.setRealName("会话测试管理员");
        return u;
    }

    private void execute(String sql) throws Exception {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    private int queryInt(String sql, Object... params) throws Exception {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private HttpServletRequest request(HttpSession session, String uri) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getContextPath".equals(name)) return "/ferry";
                    if ("getRequestURI".equals(name)) return uri;
                    if ("getSession".equals(name)) return session;
                    if ("getMethod".equals(name)) return "GET";
                    return defaultValue(method.getReturnType());
                });
    }

    private Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == char.class) return '\0';
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        return 0D;
    }

    /** 可创建新会话并携带记住登录 Cookie 的请求代理。 */
    private final class RequestState {
        private final String uri;
        private final String rememberToken;
        private SessionState session;

        private RequestState(String uri, String rememberToken) {
            this.uri = uri;
            this.rememberToken = rememberToken;
        }

        private HttpServletRequest proxy() {
            return (HttpServletRequest) Proxy.newProxyInstance(
                    AuthFilterTest.this.getClass().getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("getContextPath".equals(name)) return "/ferry";
                        if ("getRequestURI".equals(name)) return uri;
                        if ("getMethod".equals(name)) return "GET";
                        if ("getCookies".equals(name)) {
                            return rememberToken == null ? null
                                    : new Cookie[]{new Cookie(RememberMeUtil.COOKIE_NAME, rememberToken)};
                        }
                        if ("getSession".equals(name)) {
                            boolean create = args == null || args.length == 0
                                    || Boolean.TRUE.equals(args[0]);
                            if (create && (session == null || session.invalidated)) {
                                session = new SessionState(new HashMap<String, Object>());
                            }
                            return session == null || session.invalidated ? null : session.proxy();
                        }
                        return defaultValue(method.getReturnType());
                    });
        }

        private Map<String, Object> sessionAttributes() {
            return session == null ? null : session.attributes;
        }
    }

    /** 可变 Session 代理，记录 invalidate 是否被调用。 */
    private final class SessionState {
        private final Map<String, Object> attributes;
        private boolean invalidated;

        private SessionState(Map<String, Object> attributes) {
            this.attributes = attributes;
        }

        private HttpSession proxy() {
            return (HttpSession) Proxy.newProxyInstance(
                    AuthFilterTest.this.getClass().getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("getAttribute".equals(name)) return attributes.get(args[0]);
                        if ("setAttribute".equals(name)) {
                            attributes.put((String) args[0], args[1]);
                            return null;
                        }
                        if ("removeAttribute".equals(name)) {
                            attributes.remove(args[0]);
                            return null;
                        }
                        if ("invalidate".equals(name)) {
                            invalidated = true;
                            return null;
                        }
                        if ("getId".equals(name)) return "auth-test-session";
                        return defaultValue(method.getReturnType());
                    });
        }

        private boolean isInvalidated() {
            return invalidated;
        }
    }

    private static final class ResponseState {
        private String redirect;

        private HttpServletResponse proxy() {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    AuthFilterTest.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        if ("sendRedirect".equals(method.getName())) {
                            redirect = String.valueOf(args[0]);
                            return null;
                        }
                        return null;
                    });
        }
    }

    private static final class ChainState {
        private boolean called;

        private FilterChain proxy() {
            return (FilterChain) Proxy.newProxyInstance(
                    AuthFilterTest.class.getClassLoader(),
                    new Class<?>[]{FilterChain.class},
                    (proxy, method, args) -> {
                        if ("doFilter".equals(method.getName())) called = true;
                        return null;
                    });
        }
    }
}
