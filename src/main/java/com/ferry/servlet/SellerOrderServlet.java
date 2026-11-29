package com.ferry.servlet;

import com.ferry.dao.OrderDAO;
import com.ferry.entity.ChangeSeatOption;
import com.ferry.entity.Order;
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
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 售票员销售订单：列出本人经办订单，并提供支付 / 退票数据 */
@WebServlet("/seller/orders")
public class SellerOrderServlet extends HttpServlet {
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        User u = session == null ? null : (User) session.getAttribute("loginUser");
        if (u == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        if (!"seller".equals(u.getRole()) && !"admin".equals(u.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/passenger/home");
            return;
        }

        try {
            orderDAO.releaseExpiredLocks();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        String status = req.getParameter("status");
        String keyword = req.getParameter("keyword");
        if (status == null) status = "all";
        if (keyword == null) keyword = "";
        int pageSize = 10;
        int total = orderDAO.countForSeller(u.getId(), status, keyword);
        int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
        List<Order> orders = orderDAO.findForSeller(u.getId(), status, keyword, page, pageSize);
        req.setAttribute("orders", orders);
        req.setAttribute("pageData", new Page<Order>(orders, page, pageSize, total));
        req.setAttribute("pageUrl", "orders?status=" + enc(status)
                + "&keyword=" + enc(keyword) + "&page=");
        req.setAttribute("status", status);
        req.setAttribute("keyword", keyword);

        List<String> changeOptions = new ArrayList<String>();
        SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");
        Timestamp earliestChangeDepart = earliestChangeDepart(orders);
        List<ChangeSeatOption> options = earliestChangeDepart == null
                ? Collections.<ChangeSeatOption>emptyList()
                : orderDAO.findChangeSeatOptions(earliestChangeDepart);
        for (ChangeSeatOption option : options) {
            String label = option.getRouteName() + " " + fmt.format(option.getDepartTime())
                         + " " + option.getSeatNo() + "座 ￥" + option.getPrice();
            changeOptions.add(option.getScheduleId() + "|" + option.getSeatNo() + "|"
                    + option.getDepartTime().getTime() + "|" + label);
        }
        req.setAttribute("changeOptions", changeOptions);

        List<Integer> orderIds = new ArrayList<Integer>();
        for (Order o : orders) orderIds.add(o.getId());

        Map<Integer, List<String>> changeInfos = orderDAO.findChangeInfoByOrderIds(orderIds);
        req.setAttribute("changeInfos", changeInfos);
        req.setAttribute("paymentLogs", orderDAO.findPaymentLogsByOrderIds(orderIds));
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/seller/orders.jsp").forward(req, resp);
    }

    /** 当前页中最早的可改签发船时间；改签只能选同班次或更晚班次。 */
    private Timestamp earliestChangeDepart(List<Order> orders) {
        Timestamp earliest = null;
        long now = System.currentTimeMillis();
        for (Order order : orders) {
            Timestamp depart = order.getDepartTime();
            if (!"已支付".equals(order.getStatus()) || order.getTicketCount() > 1
                    || depart == null || depart.getTime() <= now) {
                continue;
            }
            if (earliest == null || depart.before(earliest)) earliest = depart;
        }
        return earliest;
    }

    private String enc(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
