package com.ferry.filter;

import com.ferry.dao.RememberTokenDAO;
import com.ferry.dao.UserDAO;
import com.ferry.entity.User;
import com.ferry.util.CsrfUtil;
import com.ferry.util.RememberMeUtil;
import com.ferry.util.SessionUtil;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 全局权限过滤器：路径级角色控制，防止垂直越权。
 * 业务 JSP 已放入 WEB-INF，只能由 Servlet 转发，不能再被浏览器直接访问。
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = "/*")
public class AuthFilter implements Filter {

    private final UserDAO userDAO = new UserDAO();
    private final RememberTokenDAO rememberTokenDAO = new RememberTokenDAO();

    /** 无需登录即可访问的路径 */
    private static final Set<String> PUBLIC = new HashSet<>(Arrays.asList(
            "/", "/index.jsp", "/login.jsp", "/register.jsp",
            "/login", "/register", "/logout"
    ));

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String ctx = req.getContextPath();
        String path = req.getRequestURI();
        if (path.startsWith(ctx)) path = path.substring(ctx.length());
        if (path.isEmpty()) path = "/";

        // 静态资源放行
        if (path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/")
                || path.equals("/favicon.ico")) {
            chain.doFilter(request, response);
            return;
        }

        // 业务 JSP 只能由 Servlet 转发（FORWARD 不会再经过本过滤器），
        // 浏览器直接请求时一律返回 404，避免绕过 Servlet 的权限与参数校验。
        if (path.endsWith(".jsp")
                && (path.startsWith("/admin/") || path.startsWith("/seller/") || path.startsWith("/passenger/"))) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 公开页面放行
        if (PUBLIC.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession s = req.getSession(false);
        User u = s == null ? null : (User) s.getAttribute("loginUser");
        if (u == null) {
            u = autoLogin(req, resp);
            s = req.getSession(false);
        }
        if (u == null) {
            resp.sendRedirect(ctx + "/login.jsp");
            return;
        }

        // 每次访问受保护页面都从数据库刷新账号状态与角色：
        // 管理员禁用或降级账号后，旧会话不能继续沿用登录时的权限。
        // 数据库暂时不可用时保留原会话，避免把故障扩大成全员掉线。
        User latest = userDAO.findById(u.getId());
        if (latest != null) {
            if (!"normal".equals(latest.getStatus())) {
                s.invalidate();
                resp.sendRedirect(ctx + "/login.jsp?reason=disabled");
                return;
            }
            if (passwordChanged(u, latest)) {
                s.invalidate();
                resp.sendRedirect(ctx + "/login.jsp?reason=password");
                return;
            }
            SessionUtil.signIn(s, latest);
            u = latest;
        }

        String role = u.getRole();
        if (path.startsWith("/admin/") && !"admin".equals(role)) {
            resp.sendRedirect(ctx + homeOf(role));
            return;
        }
        if (path.startsWith("/seller/") && !"seller".equals(role) && !"admin".equals(role)) {
            resp.sendRedirect(ctx + homeOf(role));
            return;
        }
        if (path.startsWith("/passenger/") && !"passenger".equals(role)) {
            resp.sendRedirect(ctx + homeOf(role));
            return;
        }
        chain.doFilter(request, response);
    }

    private String homeOf(String role) {
        return SessionUtil.homeOf(role);
    }

    /** 会话过期但记住登录 Cookie 有效时，重建会话并轮换 CSRF 令牌。 */
    private User autoLogin(HttpServletRequest req, HttpServletResponse resp) {
        String rawToken = RememberMeUtil.read(req);
        if (rawToken == null) return null;

        RememberTokenDAO.TokenOwner owner;
        try {
            owner = rememberTokenDAO.find(rawToken);
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            return null;
        }
        if (owner == null) {
            RememberMeUtil.clear(req, resp);
            return null;
        }

        User user = userDAO.findById(owner.getUserId());
        if (user == null || !"normal".equals(user.getStatus())
                || owner.getPasswordHash() == null
                || !owner.getPasswordHash().equals(user.getPassword())) {
            rememberTokenDAO.revoke(rawToken);
            RememberMeUtil.clear(req, resp);
            return null;
        }

        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        CsrfUtil.rotate(session);
        SessionUtil.signIn(session, user);
        return user;
    }

    /** 密码摘要变化说明密码被本人或其他管理员重置，旧会话必须重新登录。 */
    private boolean passwordChanged(User sessionUser, User latest) {
        String oldHash = sessionUser.getPassword();
        String newHash = latest.getPassword();
        return oldHash != null && newHash != null && !oldHash.equals(newHash);
    }
}
