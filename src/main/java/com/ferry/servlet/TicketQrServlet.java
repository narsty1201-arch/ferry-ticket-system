package com.ferry.servlet;

import com.ferry.dao.TicketQrDAO;
import com.ferry.entity.User;
import com.ferry.util.QrCodeUtil;
import com.ferry.util.QrPayload;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/** 输出船票二维码 PNG：仅登录用户可访问，乘客只能查看自己订单下的票。 */
@WebServlet("/ticket/qr")
public class TicketQrServlet extends HttpServlet {
    private final TicketQrDAO dao = new TicketQrDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User u = session == null ? null : (User) session.getAttribute("loginUser");
        if (u == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }

        QrPayload payload = QrPayload.parse(req.getParameter("t"));
        if (payload == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "票码格式不正确");
            return;
        }
        TicketQrDAO.Resolved ticket = dao.resolve(payload);
        if (ticket == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "船票不存在");
            return;
        }
        if ("passenger".equals(u.getRole())
                && (ticket.getOrderUserId() == null || ticket.getOrderUserId() != u.getId())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "无权查看该船票");
            return;
        }

        byte[] png;
        try {
            png = QrCodeUtil.toPng(payload.getRaw(), 260);
        } catch (IOException e) {
            e.printStackTrace();
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "二维码生成失败");
            return;
        }
        resp.setContentType("image/png");
        resp.setHeader("Cache-Control", "private, max-age=300");
        resp.setContentLength(png.length);
        resp.getOutputStream().write(png);
    }
}
