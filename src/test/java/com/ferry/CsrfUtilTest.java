package com.ferry;

import com.ferry.util.CsrfUtil;
import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class CsrfUtilTest {

    @Test
    public void tokenIsStableAndRotatedWithinSession() {
        Map<String, Object> attributes = new HashMap<String, Object>();
        HttpSession session = session(attributes);

        String first = CsrfUtil.token(session);
        String again = CsrfUtil.token(session);
        CsrfUtil.rotate(session);
        String rotated = CsrfUtil.token(session);

        assertTrue(first.matches("[A-Za-z0-9_-]{43}"));
        assertTrue(first.equals(again));
        assertNotEquals(first, rotated);
    }

    @Test
    public void validationAcceptsParameterOrHeaderAndRejectsOthers() {
        HttpSession session = session(new HashMap<String, Object>());
        String token = CsrfUtil.token(session);

        assertTrue(CsrfUtil.isValid(request(session, token, null)));
        assertTrue(CsrfUtil.isValid(request(session, null, token)));
        assertFalse(CsrfUtil.isValid(request(session, "wrong", null)));
        assertFalse(CsrfUtil.isValid(request(session, null, null)));
    }

    @Test
    public void tokenIsRejectedWhenSessionIsMissing() {
        assertFalse(CsrfUtil.isValid(request(null, "anything", null)));
    }

    private HttpSession session(Map<String, Object> attributes) {
        return (HttpSession) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getAttribute".equals(name)) return attributes.get(args[0]);
                    if ("setAttribute".equals(name)) {
                        attributes.put((String) args[0], args[1]);
                        return null;
                    }
                    if ("removeAttribute".equals(name)) {
                        attributes.remove(args[0]);
                        return null;
                    }
                    if ("getId".equals(name)) return "test-session";
                    return defaultValue(method.getReturnType());
                });
    }

    private HttpServletRequest request(HttpSession session, String parameter, String header) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getSession".equals(name)) {
                        return Boolean.TRUE.equals(args[0]) || session != null ? session : null;
                    }
                    if ("getParameter".equals(name) && CsrfUtil.PARAM.equals(args[0])) {
                        return parameter;
                    }
                    if ("getHeader".equals(name) && CsrfUtil.HEADER.equals(args[0])) {
                        return header;
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == char.class) return '\0';
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        return 0D;
    }
}
