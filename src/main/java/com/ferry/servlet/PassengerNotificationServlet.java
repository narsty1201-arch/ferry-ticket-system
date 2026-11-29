package com.ferry.servlet;

import com.ferry.dao.NotificationDAO;
import com.ferry.entity.Notification;
import com.ferry.entity.User;
import com.ferry.util.Page;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.sql.SQLException;
import java.util.List;

/** 乘客站内消息：查看取消班次等通知，并支持全部标为已读。 */
@WebServlet("/passenger/notifications")
public class PassengerNotificationServlet extends HttpServlet {
    private final NotificationDAO dao = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        User user = currentPassenger(req, resp);
        if (user == null) return;

        int pageSize = 15;
        int total = dao.countForUser(user.getId());
        int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
        List<Notification> notices = dao.findForUser(user.getId(), page, pageSize);
        req.setAttribute("pageData", new Page<Notification>(notices, page, pageSize, total));
        req.setAttribute("pageUrl", "notifications?page=");
        req.setAttribute("unread", dao.countUnread(user.getId()));
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/passenger/notifications.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        User user = currentPassenger(req, resp);
        if (user == null) return;
        if (!"readAll".equals(req.getParameter("action"))) {
            resp.sendRedirect(req.getContextPath() + "/passenger/notifications");
            return;
        }
        try {
            int updated = dao.markAllRead(user.getId());
            resp.sendRedirect(req.getContextPath() + "/passenger/notifications?msg="
                    + enc(updated > 0 ? "已将 " + updated + " 条消息标为已读" : "暂无未读消息"));
        } catch (SQLException e) {
            e.printStackTrace();
            resp.sendRedirect(req.getContextPath() + "/passenger/notifications?msg="
                    + enc("操作失败，请稍后重试"));
        }
    }

    private User currentPassenger(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return null;
        }
        if (!"passenger".equals(user.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/passenger/home");
            return null;
        }
        return user;
    }

    private String enc(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
