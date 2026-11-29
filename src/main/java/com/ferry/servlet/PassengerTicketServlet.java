package com.ferry.servlet;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 旧“我的船票”地址兼容跳转：二维码统一收敛到订单详情。 */
@WebServlet("/passenger/tickets")
public class PassengerTicketServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + "/passenger/orders");
    }
}
