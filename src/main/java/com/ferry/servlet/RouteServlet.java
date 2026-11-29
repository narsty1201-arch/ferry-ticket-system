package com.ferry.servlet;

import com.ferry.dao.RouteDAO;
import com.ferry.entity.Route;
import com.ferry.entity.User;
import com.ferry.util.DbErrorUtil;
import com.ferry.util.ParamUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/** 航线管理：list / add / edit / delete / status，仅管理员可用 */
@WebServlet("/admin/route")
public class RouteServlet extends HttpServlet {
    private final RouteDAO dao = new RouteDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;
        req.setAttribute("list", dao.findAll());
        req.setAttribute("msg", req.getParameter("msg"));
        req.getRequestDispatcher("/admin/route.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req, resp)) return;
        String action = req.getParameter("action");
        try {
            if ("delete".equals(action)) {
                int id = parseInt(req.getParameter("id"));
                int used = dao.usedBySchedules(id);
                if (used > 0) {
                    resp.sendRedirect(req.getContextPath() + "/admin/route?msg="
                            + enc("该航线仍有 " + used + " 个班次记录（含历史班次），不能删除；可改为停用"));
                } else {
                    dao.logicDelete(id);
                    resp.sendRedirect(req.getContextPath() + "/admin/route?msg="
                            + enc("航线已删除（逻辑删除）"));
                }
                return;
            }
            if ("status".equals(action)) {
                int id = parseInt(req.getParameter("id"));
                String st = "active".equals(req.getParameter("to")) ? "closed" : "active";
                dao.changeStatus(id, st);
                resp.sendRedirect(req.getContextPath() + "/admin/route?msg=" + enc("航线状态已更新"));
                return;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            resp.sendRedirect(req.getContextPath() + "/admin/route?msg="
                    + enc(DbErrorUtil.message(e, "操作失败，请稍后重试")));
            return;
        }

        Route r = new Route();
        String idStr = req.getParameter("id");
        if (idStr != null && !idStr.trim().isEmpty()) r.setId(parseInt(idStr));
        r.setRouteName(ParamUtil.trim(req, "routeName"));
        r.setStartPort(ParamUtil.trim(req, "startPort"));
        r.setEndPort(ParamUtil.trim(req, "endPort"));
        r.setDurationMin(parseInt(req.getParameter("durationMin")));
        r.setDescription(req.getParameter("description"));

        try {
            if ("edit".equals(action)) {
                dao.update(r);
            } else {
                dao.insert(r);
            }
            resp.sendRedirect(req.getContextPath() + "/admin/route?msg=" + enc("保存成功"));
        } catch (SQLException e) {
            e.printStackTrace();
            String tip = DbErrorUtil.violatesUnique(e, "UQ_route")
                    ? "航线名称+出发港+到达港不能重复"
                    : DbErrorUtil.message(e, "保存失败，请稍后重试");
            resp.sendRedirect(req.getContextPath() + "/admin/route?msg=" + enc(tip));
        }
    }

    /** 管理员校验：未登录或非 admin 跳回登录页 */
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

    private String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return ""; }
    }
}
