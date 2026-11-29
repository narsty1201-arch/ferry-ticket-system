package com.ferry.util;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 记住登录 Cookie 的读取、写入与清理。 */
public final class RememberMeUtil {
    public static final String COOKIE_NAME = "FERRY_REMEMBER";
    public static final int MAX_AGE_DAYS = 7;
    public static final int MAX_AGE_SECONDS = MAX_AGE_DAYS * 24 * 3600;

    private RememberMeUtil() {
    }

    public static String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                String value = cookie.getValue();
                return value == null || value.length() > 128 ? null : value;
            }
        }
        return null;
    }

    public static void write(HttpServletRequest request, HttpServletResponse response, String token) {
        response.addHeader("Set-Cookie", cookie(request, token, MAX_AGE_SECONDS));
    }

    public static void clear(HttpServletRequest request, HttpServletResponse response) {
        response.addHeader("Set-Cookie", cookie(request, "", 0));
    }

    private static String cookie(HttpServletRequest request, String value, int maxAge) {
        String context = request.getContextPath();
        String path = context == null || context.isEmpty() ? "/" : context;
        StringBuilder cookie = new StringBuilder();
        cookie.append(COOKIE_NAME).append('=').append(value)
              .append("; Path=").append(path)
              .append("; Max-Age=").append(maxAge)
              .append("; HttpOnly; SameSite=Lax");
        if (request.isSecure()) cookie.append("; Secure");
        return cookie.toString();
    }
}
