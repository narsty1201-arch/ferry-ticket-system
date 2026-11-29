package com.ferry.servlet;

import com.ferry.dao.OrderDAO;
import com.ferry.entity.Order;
import com.ferry.entity.Ticket;
import com.ferry.entity.User;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.List;

/** 售票员出票打印：本人经办（管理员不限）且已支付的订单可打印全部船票。 */
@WebServlet("/seller/tickets")
public class SellerTicketPrintServlet extends HttpServlet {
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        if (!"seller".equals(user.getRole()) && !"admin".equals(user.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/passenger/home");
            return;
        }

        int orderId = parseInt(req.getParameter("orderId"));
        Order order = orderId <= 0 ? null : orderDAO.findById(orderId);
        if (order == null) {
            redirect(req, resp, "订单不存在");
            return;
        }
        if ("seller".equals(user.getRole())
                && (order.getSellerId() == null || order.getSellerId() != user.getId())) {
            redirect(req, resp, "无权打印该订单：不是您经办的订单");
            return;
        }
        if (!"已支付".equals(order.getStatus()) && !"已检票".equals(order.getStatus())
                && !"已完成".equals(order.getStatus())) {
            redirect(req, resp, "订单尚未支付或已失效，不能打印船票");
            return;
        }

        List<Ticket> tickets = orderDAO.findTicketsByOrderId(orderId);
        if (tickets.isEmpty()) {
            redirect(req, resp, "该订单没有可打印的船票");
            return;
        }
        req.setAttribute("order", order);
        req.setAttribute("tickets", tickets);
        req.getRequestDispatcher("/seller/ticket_print.jsp").forward(req, resp);
    }

    private void redirect(HttpServletRequest req, HttpServletResponse resp, String msg)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + "/seller/orders?msg=" + enc(msg));
    }

    private int parseInt(String value) {
        try {
            return Integer.parseInt(value == null ? "0" : value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String enc(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
