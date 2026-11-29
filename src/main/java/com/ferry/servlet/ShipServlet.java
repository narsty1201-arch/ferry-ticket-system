package com.ferry.servlet;

import com.ferry.dao.ShipDAO;
import com.ferry.entity.Ship;
import com.ferry.entity.User;
import com.ferry.util.DbErrorUtil;
import com.ferry.util.Page;
import com.ferry.util.ParamUtil;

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

/** 船舶管理：list / add / edit / delete，仅管理员可用 */
@WebServlet("/admin/ship")
public class ShipServlet extends HttpServlet {
    private final ShipDAO dao = new ShipDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;
        String keyword = trim(req.getParameter("keyword"));
        int pageSize = 10;
        int total = dao.countForAdmin(keyword);
        int page = Page.clamp(Page.parse(req.getParameter("page"), 1), total, pageSize);
        List<Ship> list = dao.findForAdmin(keyword, page, pageSize);
        req.setAttribute("pageData", new Page<Ship>(list, page, pageSize, total));
        req.setAttribute("pageUrl", "ship?keyword=" + enc(keyword) + "&page=");
        req.setAttribute("keyword", keyword);
        req.setAttribute("list", list);
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/admin/ship.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;
        String action = req.getParameter("action");
        if ("delete".equals(action)) {
            try {
                int id = parseInt(req.getParameter("id"));
                int used = dao.usedBySchedules(id);
                if (used > 0) {
                    resp.sendRedirect(req.getContextPath() + "/admin/ship?msg="
                            + enc("该船舶仍有 " + used + " 个在用班次，不能删除"));
                } else {
                    dao.logicDelete(id);
                    resp.sendRedirect(req.getContextPath() + "/admin/ship?msg="
                            + enc("船舶已删除（逻辑删除）"));
                }
            } catch (SQLException e) {
                e.printStackTrace();
                resp.sendRedirect(req.getContextPath() + "/admin/ship?msg="
                        + enc(DbErrorUtil.message(e, "操作失败，请稍后重试")));
            }
            return;
        }
        if ("status".equals(action)) {
            try {
                int id = parseInt(req.getParameter("id"));
                String to = "active".equals(req.getParameter("to")) ? "disabled" : "active";
                int updated = dao.changeStatus(id, to);
                resp.sendRedirect(req.getContextPath() + "/admin/ship?msg="
                        + enc(updated > 0 ? "船舶状态已更新" : "船舶不存在或已被删除"));
            } catch (SQLException e) {
                e.printStackTrace();
                resp.sendRedirect(req.getContextPath() + "/admin/ship?msg="
                        + enc(DbErrorUtil.message(e, "操作失败，请稍后重试")));
            }
            return;
        }

        Ship s = new Ship();
        String idStr = req.getParameter("id");
        if (idStr != null && !idStr.trim().isEmpty()) s.setId(parseInt(idStr));
        s.setShipName(ParamUtil.trim(req, "shipName"));
        s.setTotalSeats(parseInt(req.getParameter("totalSeats")));
        s.setShipType(req.getParameter("shipType"));
        s.setDescription(req.getParameter("description"));

        try {
            if ("edit".equals(action)) {
                dao.update(s);
                resp.sendRedirect(req.getContextPath() + "/admin/ship?msg=" + enc("保存成功"));
            } else {
                // 新增船：事务同时生成船舶座位
                dao.insertWithSeats(s);
                resp.sendRedirect(req.getContextPath() + "/admin/ship?msg=" + enc("保存成功，已自动生成 " + s.getTotalSeats() + " 个座位"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            String tip = DbErrorUtil.violatesUnique(e, "UQ_ship")
                    ? "船名不能重复"
                    : DbErrorUtil.message(e, "保存失败，请稍后重试");
            resp.sendRedirect(req.getContextPath() + "/admin/ship?msg=" + enc(tip));
        }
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

    private String enc(String s) {
        try { return URLEncoder.encode(s == null ? "" : s, "UTF-8"); }
        catch (Exception e) { return ""; }
    }
}
