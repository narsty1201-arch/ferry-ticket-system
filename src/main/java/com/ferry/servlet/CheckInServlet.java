package com.ferry.servlet;

import com.ferry.dao.CheckInDAO;
import com.ferry.dao.TicketQrDAO;
import com.ferry.entity.User;
import com.ferry.util.DateRange;
import com.ferry.util.Page;
import com.ferry.util.QrPayload;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/** 售票员与管理员共用的检票控制器：检票、检票记录、检票统计 */
@WebServlet({"/seller/checkin", "/admin/checkin"})
public class CheckInServlet extends HttpServlet {
    private final CheckInDAO dao = new CheckInDAO();
    private final TicketQrDAO qrDAO = new TicketQrDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isSeller(req, resp)) return;
        User user = (User) req.getSession().getAttribute("loginUser");
        String action = req.getParameter("action");
        String view = "/seller/checkin.jsp";
        String keyword = trim(req.getParameter("keyword"));
        String status = trim(req.getParameter("status"));
        if (!"成功".equals(status) && !"失败".equals(status)) status = "all";
        String startText = trim(req.getParameter("startDate"));
        String endText = trim(req.getParameter("endDate"));
        DateRange range = DateRange.parse(startText, endText);
        String dateError = range.error();
        if (range.hasError()) range = DateRange.all();

        if ("records".equals(action)) {
            int pageSize = 15;
            Integer sellerId = "admin".equals(user.getRole()) ? null : user.getId();
            int total = dao.countCheckIns(sellerId, keyword, status,
                    range.startInclusive(), range.endExclusive());
            int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
            req.setAttribute("pageData", new Page<Map<String, Object>>(
                    dao.listCheckIns(sellerId, keyword, status, range.startInclusive(),
                            range.endExclusive(), page, pageSize), page, pageSize, total));
            req.setAttribute("pageUrl", "checkin?action=records&status=" + enc(status)
                    + "&keyword=" + enc(keyword) + "&startDate=" + enc(startText)
                    + "&endDate=" + enc(endText) + "&page=");
            view = "/seller/checkin_records.jsp";
        } else if ("stats".equals(action)) {
            int pageSize = 10;
            Integer sellerId = "admin".equals(user.getRole()) ? null : user.getId();
            int total = dao.countCheckInStats(keyword, range.startInclusive(),
                    range.endExclusive(), sellerId);
            int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
            req.setAttribute("pageData", new Page<Map<String, Object>>(
                    dao.listCheckInStats(keyword, range.startInclusive(), range.endExclusive(),
                            page, pageSize, sellerId), page, pageSize, total));
            req.setAttribute("scopeLabel", sellerId == null
                    ? "全站所有班次" : "本人经办销售订单涉及的班次");
            req.setAttribute("pageUrl", "checkin?action=stats&keyword=" + enc(keyword)
                    + "&startDate=" + enc(startText) + "&endDate=" + enc(endText) + "&page=");
            view = "/seller/checkin_stats.jsp";
        }
        req.setAttribute("keyword", keyword);
        req.setAttribute("status", status);
        req.setAttribute("startDate", startText);
        req.setAttribute("endDate", endText);
        req.setAttribute("dateError", dateError);
        req.getRequestDispatcher(view).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isSeller(req, resp)) return;
        HttpSession session = req.getSession();
        User u = (User) session.getAttribute("loginUser");
        String orderNo;
        Integer ticketId = null;

        String qrText = req.getParameter("qr");
        if (qrText != null && !qrText.trim().isEmpty()) {
            QrPayload payload = QrPayload.parse(qrText);
            if (payload == null) {
                resp.sendRedirect(req.getContextPath() + checkinPath(u) + "?msg="
                        + enc("检票失败：票码格式不正确，请重新扫描二维码"));
                return;
            }
            TicketQrDAO.Resolved resolved = qrDAO.resolve(payload);
            if (resolved == null) {
                resp.sendRedirect(req.getContextPath() + checkinPath(u) + "?msg="
                        + enc("检票失败：票码无效或船票不存在"));
                return;
            }
            orderNo = resolved.getOrderNo();
            ticketId = resolved.getTicketId();
        } else {
            orderNo = req.getParameter("orderNo");
            if (orderNo == null || orderNo.trim().isEmpty()) {
                resp.sendRedirect(req.getContextPath() + checkinPath(u) + "?msg="
                        + enc("请扫描二维码，或输入订单号"));
                return;
            }
            orderNo = orderNo.trim();
            String ticketIdText = req.getParameter("ticketId");
            if (ticketIdText != null && !ticketIdText.trim().isEmpty()) {
                try {
                    ticketId = Integer.valueOf(ticketIdText.trim());
                } catch (NumberFormatException e) {
                    resp.sendRedirect(req.getContextPath() + checkinPath(u) + "?msg="
                            + enc("船票编号格式不正确"));
                    return;
                }
            }
        }
        String err = dao.checkIn(orderNo, ticketId, u.getId());
        if (err != null) {
            resp.sendRedirect(req.getContextPath() + checkinPath(u) + "?msg=" + enc("检票失败：" + err)
                    + "&orderNo=" + enc(orderNo));
        } else {
            req.setAttribute("details", dao.findTicketDetails(orderNo));
            req.setAttribute("msg", "检票成功！乘客已登船");
            req.getRequestDispatcher("/seller/checkin_success.jsp").forward(req, resp);
        }
    }

    private boolean isSeller(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("loginUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return false;
        }
        User u = (User) s.getAttribute("loginUser");
        if (!"seller".equals(u.getRole()) && !"admin".equals(u.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/passenger/home");
            return false;
        }
        return true;
    }

    private String checkinPath(User user) {
        return "admin".equals(user.getRole()) ? "/admin/checkin" : "/seller/checkin";
    }

    private String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return ""; }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
