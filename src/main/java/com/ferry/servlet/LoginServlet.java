package com.ferry.servlet;

import com.ferry.dao.UserDAO;
import com.ferry.dao.RememberTokenDAO;
import com.ferry.entity.User;
import com.ferry.util.CsrfUtil;
import com.ferry.util.ParamUtil;
import com.ferry.util.PasswordUtil;
import com.ferry.util.RememberMeUtil;
import com.ferry.util.SessionUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Date;

/** 登录：校验账号密码 + 账号锁定 + 按角色跳转（照搬旧项目 LoginServlet 的套路） */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private static final String CREDENTIAL_ERROR = "用户名或密码错误；连续错误 5 次将锁定 10 分钟";
    private static final String DUMMY_HASH = PasswordUtil.hash("ferry-login-dummy");

    private final UserDAO userDAO = new UserDAO();
    private final RememberTokenDAO rememberTokenDAO = new RememberTokenDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String username = ParamUtil.trim(req, "username");
        String password = ParamUtil.trim(req, "password");

        User user = null;
        String error = null;

        if (username.isEmpty() || password.isEmpty()) {
            error = "请输入用户名和密码";
        } else {
            try {
                user = userDAO.findByUsername(username);
            } catch (SQLException e) {
                e.printStackTrace();
                resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                req.setAttribute("error", "登录服务暂时不可用，请稍后重试");
                req.setAttribute("username", username);
                req.getRequestDispatcher("/login.jsp").forward(req, resp);
                return;
            }
            if (user == null) {
                PasswordUtil.verify(password, DUMMY_HASH);
                userDAO.recordFail(username);
                error = CREDENTIAL_ERROR;
            } else if (!PasswordUtil.verify(password, user.getPassword())) {
                userDAO.recordFail(username);
                error = CREDENTIAL_ERROR;
            } else if ("disabled".equals(user.getStatus())) {
                error = "账号已被禁用，请联系管理员";
            } else if (user.getLockUntil() != null && user.getLockUntil().after(new Date())) {
                error = "密码错误次数过多，账号已锁定10分钟";
            }
        }

        if (error != null) {
            req.setAttribute("error", error);
            req.setAttribute("username", username);
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }

        // 登录成功：重建会话，防止会话固定，并轮换 CSRF 令牌
        userDAO.clearFail(username);
        // 旧 MD5 摘要在用户成功登录后无感升级，避免强制全员改密。
        if (PasswordUtil.needsUpgrade(user.getPassword())) {
            String upgraded = PasswordUtil.hash(password);
            if (userDAO.updatePassword(user.getId(), upgraded)) {
                user.setPassword(upgraded);
            }
        }
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        CsrfUtil.rotate(session);
        SessionUtil.signIn(session, user);
        updateRememberCookie(req, resp, user);

        resp.sendRedirect(req.getContextPath() + SessionUtil.homeOf(user.getRole()));
    }

    private void updateRememberCookie(HttpServletRequest req, HttpServletResponse resp, User user) {
        String existing = RememberMeUtil.read(req);
        if (existing != null) rememberTokenDAO.revoke(existing);
        if (!"1".equals(req.getParameter("remember"))) {
            RememberMeUtil.clear(req, resp);
            return;
        }
        try {
            String token = rememberTokenDAO.issue(user.getId(), user.getPassword());
            RememberMeUtil.write(req, resp, token);
        } catch (SQLException e) {
            e.printStackTrace();
            RememberMeUtil.clear(req, resp);
        }
    }
}
