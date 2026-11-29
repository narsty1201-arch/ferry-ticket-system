package com.ferry.filter;

import org.junit.Test;

import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 所有响应都应带上基础安全头，并由 CSP 限制外部资源。 */
public class SecurityHeadersFilterTest {

    @Test
    public void addsSecurityHeadersAndContinuesChain() throws Exception {
        Map<String, String> headers = new HashMap<String, String>();
        boolean[] called = {false};
        HttpServletRequest request = request("/admin/home");
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("setHeader".equals(method.getName())) {
                        headers.put(String.valueOf(args[0]), String.valueOf(args[1]));
                    }
                    return null;
                });
        FilterChain chain = (FilterChain) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{FilterChain.class},
                (proxy, method, args) -> {
                    if ("doFilter".equals(method.getName())) called[0] = true;
                    return null;
                });

        new SecurityHeadersFilter().doFilter(request, response, chain);

        assertTrue(called[0]);
        assertEquals("nosniff", headers.get("X-Content-Type-Options"));
        assertEquals("SAMEORIGIN", headers.get("X-Frame-Options"));
        assertEquals("same-origin", headers.get("Referrer-Policy"));
        assertEquals("camera=(), microphone=(), geolocation=()",
                headers.get("Permissions-Policy"));
        assertEquals("same-origin", headers.get("Cross-Origin-Opener-Policy"));
        assertEquals("same-origin", headers.get("Cross-Origin-Resource-Policy"));
        assertEquals("none", headers.get("X-Permitted-Cross-Domain-Policies"));
        assertEquals("no-store", headers.get("Cache-Control"));
        assertEquals("no-cache", headers.get("Pragma"));
        String csp = headers.get("Content-Security-Policy");
        assertTrue(csp, csp.contains("default-src 'self'"));
        assertTrue(csp, csp.contains("object-src 'none'"));
        assertTrue(csp, csp.contains("frame-ancestors 'self'"));
    }

    @Test
    public void keepsStaticResourcesCacheable() throws Exception {
        Map<String, String> headers = new HashMap<String, String>();
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("setHeader".equals(method.getName())) {
                        headers.put(String.valueOf(args[0]), String.valueOf(args[1]));
                    }
                    return null;
                });
        FilterChain chain = (FilterChain) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{FilterChain.class},
                (proxy, method, args) -> null);

        new SecurityHeadersFilter().doFilter(request("/css/style.css"), response, chain);

        assertEquals(null, headers.get("Cache-Control"));
        assertEquals(null, headers.get("Pragma"));
        assertEquals("nosniff", headers.get("X-Content-Type-Options"));
    }

    private HttpServletRequest request(String uri) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getRequestURI".equals(method.getName())) return uri;
                    return null;
                });
    }
}
