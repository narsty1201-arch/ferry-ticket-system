package com.ferry.util;

import com.ferry.entity.User;

import javax.servlet.http.HttpSession;

/** 登录会话写入与角色首页的统一入口。 */
public final class SessionUtil {
    private SessionUtil() {
    }

    public static void signIn(HttpSession session, User user) {
        session.setAttribute("loginUser", user);
        session.setAttribute("userId", user.getId());
        session.setAttribute("userName", user.getRealName());
        session.setAttribute("userCard", user.getIdCard());
        session.setAttribute("userPhone", user.getPhone());
        session.setAttribute("role", user.getRole());
    }

    public static String homeOf(String role) {
        if ("admin".equals(role)) return "/admin/home";
        if ("seller".equals(role)) return "/seller/home";
        return "/passenger/home";
    }
}
