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

/** 我的订单页：列出当前用户的订单，并批量带出资金流水与历史改签记录 */
@WebServlet("/passenger/orders")
public class OrderServlet extends HttpServlet {
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loginUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        User u = (User) session.getAttribute("loginUser");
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
        int total = orderDAO.countForPassenger(u.getId(), status, keyword);
        int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
        List<Order> orders = orderDAO.findForPassenger(u.getId(), status, keyword, page, pageSize);
        req.setAttribute("orders", orders);
        req.setAttribute("pageData", new Page<Order>(orders, page, pageSize, total));
        req.setAttribute("pageUrl", "orders?status=" + enc(status)
                + "&keyword=" + enc(keyword) + "&page=");
        req.setAttribute("status", status);
        req.setAttribute("keyword", keyword);

        // 可改签目标：仍未发船的班次 + 可售座位；带上发船时间给页面按订单筛选。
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

        // 批量查询改签记录与资金流水，避免 N+1
        Map<Integer, List<String>> changeInfos = orderDAO.findChangeInfoByOrderIds(orderIds);
        req.setAttribute("changeInfos", changeInfos);
        req.setAttribute("paymentLogs", orderDAO.findPaymentLogsByOrderIds(orderIds));
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/passenger/orders.jsp").forward(req, resp);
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
