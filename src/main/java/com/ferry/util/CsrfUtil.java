package com.ferry.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** 会话级 CSRF 令牌：登录、注册和所有状态变更表单都必须携带。 */
public final class CsrfUtil {
    public static final String PARAM = "_csrf";
    public static final String HEADER = "X-CSRF-Token";

    private static final String SESSION_KEY = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private CsrfUtil() {
    }

    public static String token(HttpSession session) {
        if (session == null) return "";
        synchronized (session) {
            Object existing = session.getAttribute(SESSION_KEY);
            if (existing instanceof String && !((String) existing).isEmpty()) {
                return (String) existing;
            }
            return createToken(session);
        }
    }

    public static void rotate(HttpSession session) {
        if (session == null) return;
        synchronized (session) {
            createToken(session);
        }
    }

    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return false;
        Object stored = session.getAttribute(SESSION_KEY);
        if (!(stored instanceof String) || ((String) stored).isEmpty()) return false;

        String actual = request.getParameter(PARAM);
        if (actual == null || actual.isEmpty()) actual = request.getHeader(HEADER);
        return secureEquals((String) stored, actual);
    }

    private static String createToken(HttpSession session) {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_KEY, token);
        return token;
    }

    private static boolean secureEquals(String expected, String actual) {
        if (actual == null || actual.length() > 128) return false;
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
