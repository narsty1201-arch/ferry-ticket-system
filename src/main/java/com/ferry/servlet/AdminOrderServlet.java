package com.ferry.servlet;

import com.ferry.dao.OrderDAO;
import com.ferry.entity.Order;
import com.ferry.entity.Ticket;
import com.ferry.entity.User;
import com.ferry.util.DateRange;
import com.ferry.util.ExcelExportUtil;
import com.ferry.util.Page;
import com.ferry.util.PrivacyUtil;
import com.ferry.util.XlsxWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 管理员 - 订单管理：查看全部订单，按状态 / 关键字筛选 */
@WebServlet("/admin/orders")
public class AdminOrderServlet extends HttpServlet {
    private final OrderDAO dao = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;

        String status = trim(req.getParameter("status"));
        String keyword = trim(req.getParameter("keyword"));
        String departDate = trim(req.getParameter("departDate"));
        String scheduleText = trim(req.getParameter("scheduleId"));
        if (status.isEmpty()) status = "all";

        String filterError = null;
        Integer scheduleId = null;
        if (!scheduleText.isEmpty()) {
            try {
                scheduleId = Integer.valueOf(scheduleText);
                if (scheduleId <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                filterError = "班次ID必须是正整数";
                scheduleId = null;
            }
        }
        DateRange travelRange = departDate.isEmpty()
                ? DateRange.all() : DateRange.parse(departDate, departDate);
        if (travelRange.hasError()) {
            filterError = joinError(filterError, travelRange.error());
            travelRange = DateRange.all();
        }
        if ("xlsx".equals(req.getParameter("format")) && filterError != null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, filterError);
            return;
        }

        if ("xlsx".equals(req.getParameter("format"))) {
            export(ordersForExport(status, keyword, scheduleId, travelRange),
                    resp, status, keyword, departDate, scheduleId);
            return;
        }

        int pageSize = 10;
        int total = dao.countForAdmin(status, keyword, scheduleId,
                travelRange.startInclusive(), travelRange.endExclusive());
        int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
        List<Order> orders = dao.findForAdmin(status, keyword, scheduleId,
                travelRange.startInclusive(), travelRange.endExclusive(), page, pageSize);

        List<Integer> orderIds = new ArrayList<Integer>();
        for (Order o : orders) orderIds.add(o.getId());
        Map<Integer, List<String>> paymentLogs = dao.findPaymentLogsByOrderIds(orderIds);

        req.setAttribute("pageData", new Page<Order>(orders, page, pageSize, total));
        req.setAttribute("pageUrl", "orders?status=" + enc(status)
                + "&keyword=" + enc(keyword) + "&departDate=" + enc(departDate)
                + "&scheduleId=" + (scheduleId == null ? "" : scheduleId) + "&page=");
        req.setAttribute("paymentLogs", paymentLogs);
        req.setAttribute("status", status);
        req.setAttribute("keyword", keyword);
        req.setAttribute("departDate", departDate);
        req.setAttribute("scheduleId", scheduleId);
        req.setAttribute("filterError", filterError);
        req.setAttribute("exportUrl", "orders?format=xlsx&status=" + enc(status)
                + "&keyword=" + enc(keyword) + "&departDate=" + enc(departDate)
                + "&scheduleId=" + (scheduleId == null ? "" : scheduleId));
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/admin/orders.jsp").forward(req, resp);
    }

    private List<Order> ordersForExport(String status, String keyword, Integer scheduleId,
            DateRange travelRange) {
        return dao.findAllForAdmin(status, keyword, scheduleId,
                travelRange.startInclusive(), travelRange.endExclusive());
    }

    private void export(List<Order> orders, HttpServletResponse resp,
            String status, String keyword, String departDate, Integer scheduleId)
            throws IOException {
        XlsxWriter workbook = new XlsxWriter();
        int ticketCount = 0;
        for (Order order : orders) ticketCount += order.getTickets().size();

        XlsxWriter.Sheet info = workbook.addSheet("导出说明");
        info.header("项目", "内容")
            .row("导出时间", ExcelExportUtil.formatTime(new java.util.Date()))
            .row("状态筛选", "all".equals(status) ? "全部" : status)
            .row("关键字筛选", keyword == null || keyword.isEmpty() ? "无" : keyword)
            .row("发船日期筛选", departDate == null || departDate.isEmpty() ? "不限" : departDate)
            .row("班次筛选", scheduleId == null ? "不限" : "班次ID " + scheduleId)
            .row("订单数", orders.size())
            .row("船票数", ticketCount)
            .row("隐私说明", "身份证与手机号已脱敏；仅管理员可导出");

        XlsxWriter.Sheet sheet = workbook.addSheet("订单明细");
        sheet.header("订单号", "订单ID", "状态", "订单金额", "乘客姓名", "座位",
                "航线", "船舶", "发船时间", "下单时间", "支付时间", "退款金额",
                "退款原因", "退款时间", "售票员ID", "班次ID");
        for (Order o : orders) {
            sheet.row(text(o.getOrderNo()), o.getId(), text(o.getStatus()),
                    o.getTotalAmount(), text(o.getPassengerName()), text(o.getSeatNo()),
                    text(o.getRouteName()), text(o.getShipName()),
                    ExcelExportUtil.formatTime(o.getDepartTime()),
                    ExcelExportUtil.formatTime(o.getCreateTime()),
                    ExcelExportUtil.formatTime(o.getPayTime()),
                    o.getRefundAmount(), text(o.getRefundReason()),
                    ExcelExportUtil.formatTime(o.getRefundTime()),
                    o.getSellerId() == null ? "" : o.getSellerId(), o.getScheduleId());
        }

        XlsxWriter.Sheet tickets = workbook.addSheet("船票明细");
        tickets.header("订单号", "票ID", "乘客姓名", "身份证（脱敏）", "手机号（脱敏）",
                "座位", "票价", "票状态", "票码", "航线", "发船时间");
        for (Order o : orders) {
            for (Ticket t : o.getTickets()) {
                tickets.row(text(o.getOrderNo()), t.getId(), text(t.getPassengerName()),
                        PrivacyUtil.maskIdCard(t.getIdCard()),
                        PrivacyUtil.maskPhone(t.getPassengerPhone()),
                        text(t.getSeatNo()), t.getPrice(), text(t.getStatus()),
                        text(t.getQrCode()), text(o.getRouteName()),
                        ExcelExportUtil.formatTime(o.getDepartTime()));
            }
        }
        ExcelExportUtil.send(resp, "订单明细", workbook);
    }

    private Object text(Object value) {
        return value == null ? "" : value;
    }

    private boolean isAdmin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        User u = session == null ? null : (User) session.getAttribute("loginUser");
        if (u == null || !"admin".equals(u.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return false;
        }
        return true;
    }

    private String enc(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String joinError(String current, String extra) {
        return current == null || current.isEmpty() ? extra : current + "；" + extra;
    }
}
