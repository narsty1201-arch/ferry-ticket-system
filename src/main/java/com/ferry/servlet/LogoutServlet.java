package com.ferry.servlet;

import com.ferry.dao.RememberTokenDAO;
import com.ferry.util.RememberMeUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    private final RememberTokenDAO rememberTokenDAO = new RememberTokenDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String token = RememberMeUtil.read(req);
        if (token != null) rememberTokenDAO.revoke(token);
        RememberMeUtil.clear(req, resp);
        javax.servlet.http.HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        resp.sendRedirect(req.getContextPath() + "/login.jsp");
    }
}
