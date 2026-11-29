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

/** 输出船票二维码 PNG：按角色校验订单归属，且只为仍可检票的船票生成。 */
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

        int ticketId = parsePositiveInt(req.getParameter("ticketId"));
        if (ticketId <= 0) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "船票参数不正确");
            return;
        }
        TicketQrDAO.TicketAccess ticket = dao.findTicketAccess(ticketId);
        if (!dao.canView(ticket, u.getRole(), u.getId())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "船票不存在");
            return;
        }
        if (!dao.isQrAvailable(ticket)) {
            resp.sendError(HttpServletResponse.SC_GONE,
                    "该船票的检票二维码已失效：订单已退票、已完成，或已过检票关闭时间");
            return;
        }

        String payload = QrPayload.display(ticket.getQrCode(), ticket.getOrderNo(),
                ticket.getTicketId());
        if (payload.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_GONE, "该船票没有可用的检票二维码");
            return;
        }

        byte[] png;
        try {
            png = QrCodeUtil.toPng(payload, 260);
        } catch (IOException e) {
            e.printStackTrace();
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "二维码生成失败");
            return;
        }
        resp.setContentType("image/png");
        resp.setHeader("Cache-Control", "private, no-store, max-age=0");
        resp.setHeader("Pragma", "no-cache");
        resp.setContentLength(png.length);
        resp.getOutputStream().write(png);
    }

    private int parsePositiveInt(String value) {
        try {
            int parsed = Integer.parseInt(value == null ? "0" : value.trim());
            return parsed > 0 ? parsed : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
