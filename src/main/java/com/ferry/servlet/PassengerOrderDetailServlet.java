package com.ferry.servlet;

import com.ferry.dao.OrderDAO;
import com.ferry.entity.Order;
import com.ferry.entity.User;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

/** 乘客订单详情：仅允许查看本人订单，并在详情内按票展示检票二维码。 */
@WebServlet("/passenger/orders/detail")
public class PassengerOrderDetailServlet extends HttpServlet {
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
        if (!"passenger".equals(user.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/passenger/home");
            return;
        }

        int orderId = parsePositiveInt(req.getParameter("id"));
        Order order = orderId <= 0 ? null : orderDAO.findByIdForPassenger(orderId, user.getId());
        if (order == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "订单不存在");
            return;
        }

        List<String> changeInfos = orderDAO.findChangeInfo(orderId);
        req.setAttribute("order", order);
        req.setAttribute("changeInfos", changeInfos);
        req.setAttribute("paymentLogs", orderDAO.findPaymentLogs(orderId));
        req.getRequestDispatcher("/passenger/order_detail.jsp").forward(req, resp);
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
