package com.ferry.servlet;

import com.ferry.dao.RouteDAO;
import com.ferry.dao.ScheduleDAO;
import com.ferry.dao.ShipDAO;
import com.ferry.entity.Route;
import com.ferry.entity.Schedule;
import com.ferry.entity.SeatCell;
import com.ferry.entity.Ship;
import com.ferry.entity.User;
import com.ferry.util.DateRange;
import com.ferry.util.DbErrorUtil;
import com.ferry.util.Page;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** 班次管理：单条/批量创建、状态切换与取消退票，仅管理员可用。 */
@WebServlet("/admin/schedule")
public class ScheduleServlet extends HttpServlet {
    private static final int MAX_BATCH_DAYS = 31;
    private static final int MAX_TIMES_PER_DAY = 12;
    private static final int MAX_BATCH_TOTAL = 120;

    private final ScheduleDAO dao = new ScheduleDAO();
    private final RouteDAO routeDAO = new RouteDAO();
    private final ShipDAO shipDAO = new ShipDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;
        if ("detail".equals(trim(req.getParameter("action")))) {
            loadDetailPage(req, resp);
            return;
        }
        loadListPage(req, resp, req.getParameter("msg"));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;
        String action = req.getParameter("action");
        if ("batch".equals(action)) {
            handleBatch(req, resp);
            return;
        }
        if ("cancel".equals(action) || "status".equals(action)) {
            int id = parseInt(req.getParameter("id"));
            String err;
            String msg;
            try {
                if ("cancel".equals(action)) {
                    err = dao.cancelSchedule(id);
                    msg = err == null ? "班次已取消，相关订单已自动全额退票" : "取消失败：" + err;
                } else {
                    String to = req.getParameter("to");
                    err = dao.updateStatus(id, to);
                    msg = err == null ? "班次状态已改为「" + to + "」" : err;
                }
            } catch (SQLException e) {
                e.printStackTrace();
                msg = DbErrorUtil.message(e, "操作失败，请稍后重试");
            }
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc(msg));
            return;
        }

        String idStr = req.getParameter("id");

        Schedule s = new Schedule();
        if (idStr != null && !idStr.trim().isEmpty()) s.setId(parseInt(idStr));
        s.setRouteId(parseInt(req.getParameter("routeId")));
        s.setShipId(parseInt(req.getParameter("shipId")));
        if (s.getRouteId() <= 0 || s.getShipId() <= 0) {
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("请选择航线和船舶"));
            return;
        }
        try {
            s.setDepartTime(parseTime(req.getParameter("departTime")));
        } catch (Exception e) {
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("发船时间格式应为 yyyy-MM-dd HH:mm"));
            return;
        }
        try {
            s.setPrice(new BigDecimal(req.getParameter("price")));
        } catch (Exception e) {
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("票价格式不正确"));
            return;
        }
        if (s.getPrice() == null || s.getPrice().signum() <= 0) {
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("票价必须大于 0"));
            return;
        }
        s.setTotalSeats(parseInt(req.getParameter("totalSeats")));
        if (s.getTotalSeats() <= 0) {
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("座位数必须大于 0"));
            return;
        }
        if ("edit".equals(action)) s.setStatus(req.getParameter("status"));

        // 时间冲突校验：同一艘船的运营区间不能重叠
        if (dao.timeConflict(s.getShipId(), s.getRouteId(), s.getDepartTime(), s.getId())) {
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("时间冲突：该船在该时段已有班次"));
            return;
        }

        try {
            if ("edit".equals(action)) {
                dao.update(s);
                resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc("保存成功"));
            } else {
                dao.insertWithSeats(s);   // 事务：插入班次 + 初始化座位
                resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg="
                        + enc("班次创建成功，已自动生成 " + s.getTotalSeats() + " 个座位"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            String tip = DbErrorUtil.violatesUnique(e, "UX_sched_ship_time_active")
                    ? "该船舶在此发船时间已有班次，请刷新后重试"
                    : DbErrorUtil.message(e, "保存失败，请稍后重试");
            resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc(tip));
        }
    }

    private void handleBatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int routeId = parseInt(req.getParameter("routeId"));
        int shipId = parseInt(req.getParameter("shipId"));
        if (routeId <= 0 || shipId <= 0) {
            redirect(req, resp, "请选择航线和船舶");
            return;
        }

        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(trim(req.getParameter("startDate")),
                    DateTimeFormatter.ISO_LOCAL_DATE);
            end = LocalDate.parse(trim(req.getParameter("endDate")),
                    DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            redirect(req, resp, "批量日期格式不正确");
            return;
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days < 1) {
            redirect(req, resp, "结束日期不能早于开始日期");
            return;
        }
        if (days > MAX_BATCH_DAYS) {
            redirect(req, resp, "单次最多生成 " + MAX_BATCH_DAYS + " 天班次");
            return;
        }

        Set<LocalTime> times = new TreeSet<LocalTime>();
        String rawTimes = trim(req.getParameter("departTimes"));
        if (rawTimes.isEmpty()) {
            redirect(req, resp, "请填写每日发船时间");
            return;
        }
        for (String token : rawTimes.split("[,，;；\\s]+")) {
            if (token.isEmpty()) continue;
            try {
                LocalTime time = LocalTime.parse(token, DateTimeFormatter.ofPattern("HH:mm"));
                if (!times.add(time)) {
                    redirect(req, resp, "每日发船时间不能重复：" + token);
                    return;
                }
            } catch (Exception e) {
                redirect(req, resp, "发船时间格式应为 HH:mm：" + token);
                return;
            }
        }
        if (times.isEmpty() || times.size() > MAX_TIMES_PER_DAY) {
            redirect(req, resp, "每日最多 " + MAX_TIMES_PER_DAY + " 个发船时间");
            return;
        }
        if (days * times.size() > MAX_BATCH_TOTAL) {
            redirect(req, resp, "单次最多生成 " + MAX_BATCH_TOTAL + " 个班次");
            return;
        }

        BigDecimal price;
        try {
            price = new BigDecimal(trim(req.getParameter("price")));
        } catch (Exception e) {
            redirect(req, resp, "票价格式不正确");
            return;
        }
        if (price.signum() <= 0) {
            redirect(req, resp, "票价必须大于 0");
            return;
        }
        int totalSeats = parseInt(req.getParameter("totalSeats"));
        if (totalSeats <= 0) {
            redirect(req, resp, "座位数必须大于 0");
            return;
        }

        Timestamp now = new Timestamp(System.currentTimeMillis());
        List<Schedule> schedules = new ArrayList<Schedule>();
        for (long offset = 0; offset < days; offset++) {
            LocalDate date = start.plusDays(offset);
            for (LocalTime time : times) {
                Timestamp depart = Timestamp.valueOf(date.atTime(time));
                if (!depart.after(now)) {
                    redirect(req, resp, "发船时间必须晚于当前时间：" + depart);
                    return;
                }
                Schedule s = new Schedule();
                s.setRouteId(routeId);
                s.setShipId(shipId);
                s.setDepartTime(depart);
                s.setPrice(price);
                s.setTotalSeats(totalSeats);
                schedules.add(s);
            }
        }

        try {
            int count = dao.insertBatchWithSeats(schedules);
            redirect(req, resp, "批量创建成功：" + count + " 个班次，共初始化 "
                    + (count * totalSeats) + " 个座位");
        } catch (SQLException e) {
            e.printStackTrace();
            String tip = DbErrorUtil.violatesUnique(e, "UX_sched_ship_time_active")
                    ? "所选时间已有班次，请刷新后重试"
                    : DbErrorUtil.message(e, "批量创建失败，请稍后重试");
            redirect(req, resp, "批量创建失败：" + tip);
        }
    }

    /** 加载列表页需要的数据：班次列表 + 航线/船舶下拉选项 */
    private void loadListPage(HttpServletRequest req, HttpServletResponse resp, String msg)
            throws ServletException, IOException {
        String filterError = null;
        Integer routeId = null;
        String routeText = trim(req.getParameter("routeId"));
        if (!routeText.isEmpty()) {
            try {
                int parsed = Integer.parseInt(routeText);
                if (parsed > 0) routeId = parsed;
                else filterError = "航线筛选参数不正确";
            } catch (NumberFormatException e) {
                filterError = "航线筛选参数不正确";
            }
        }

        String status = trim(req.getParameter("status"));
        if (status.isEmpty()) status = "all";
        if (!"all".equals(status) && !isScheduleStatus(status)) {
            filterError = joinError(filterError, "班次状态筛选参数不正确");
            status = "all";
        }

        DateRange range = DateRange.parse(trim(req.getParameter("startDate")),
                trim(req.getParameter("endDate")));
        if (range.hasError()) {
            filterError = joinError(filterError, range.error());
            range = DateRange.all();
        }

        dao.refreshExpired();
        int pageSize = 15;
        int total = dao.countForAdmin(routeId, status,
                range.startInclusive(), range.endExclusive());
        int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
        List<Schedule> list = dao.findForAdmin(routeId, status,
                range.startInclusive(), range.endExclusive(), page, pageSize);
        req.setAttribute("pageData", new Page<Schedule>(list, page, pageSize, total));
        req.setAttribute("list", list);
        req.setAttribute("routes", routeDAO.findAll());
        req.setAttribute("ships", shipDAO.findAll());
        req.setAttribute("msg", msg);
        req.setAttribute("filterError", filterError);
        req.setAttribute("routeId", routeId);
        req.setAttribute("status", status);
        req.setAttribute("startDate", range.startText());
        req.setAttribute("endDate", range.endText());
        req.setAttribute("pageUrl", "schedule?routeId="
                + (routeId == null ? "" : routeId)
                + "&status=" + enc(status)
                + "&startDate=" + enc(range.startText())
                + "&endDate=" + enc(range.endText())
                + "&page=");
        req.getRequestDispatcher("/admin/schedule.jsp").forward(req, resp);
    }

    /** 加载班次详情与只读座位分布。 */
    private void loadDetailPage(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int id = parseInt(req.getParameter("id"));
        if (id <= 0) {
            redirect(req, resp, "班次参数不正确");
            return;
        }
        dao.refreshExpired();
        Schedule schedule = dao.findById(id);
        if (schedule == null) {
            redirect(req, resp, "班次不存在、已取消或已删除");
            return;
        }
        List<SeatCell> seatMap = dao.findSeatMap(id);
        int available = 0;
        int locked = 0;
        int sold = 0;
        for (SeatCell cell : seatMap) {
            if (cell.isAvailable()) available++;
            else if ("锁定".equals(cell.getStatus())) locked++;
            else if ("已售".equals(cell.getStatus())) sold++;
        }
        req.setAttribute("sched", schedule);
        req.setAttribute("seatMap", seatMap);
        req.setAttribute("availableCount", available);
        req.setAttribute("lockedCount", locked);
        req.setAttribute("soldCount", sold);
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/admin/schedule_detail.jsp").forward(req, resp);
    }

    private boolean isScheduleStatus(String status) {
        return "待发布".equals(status) || "售票中".equals(status)
                || "已发船".equals(status) || "已完成".equals(status);
    }

    private String joinError(String current, String extra) {
        return current == null || current.isEmpty() ? extra : current + "；" + extra;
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

    private int parseInt(String s) {
        try { return Integer.parseInt(s == null ? "0" : s.trim()); }
        catch (NumberFormatException e) { return 0; }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private void redirect(HttpServletRequest req, HttpServletResponse resp, String msg)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + "/admin/schedule?msg=" + enc(msg));
    }

    private Timestamp parseTime(String s) throws Exception {
        return new Timestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm").parse(s.trim()).getTime());
    }

    private String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return ""; }
    }
}
