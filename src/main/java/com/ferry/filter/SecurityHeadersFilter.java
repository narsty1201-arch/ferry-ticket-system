package com.ferry.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 为所有响应补上浏览器侧的基础安全头。 */
@WebFilter(filterName = "SecurityHeadersFilter", urlPatterns = "/*")
public class SecurityHeadersFilter implements Filter {
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletResponse resp = (HttpServletResponse) response;
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "SAMEORIGIN");
        resp.setHeader("Referrer-Policy", "same-origin");
        resp.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        resp.setHeader("Cross-Origin-Opener-Policy", "same-origin");
        resp.setHeader("Cross-Origin-Resource-Policy", "same-origin");
        resp.setHeader("X-Permitted-Cross-Domain-Policies", "none");
        if (!isStatic(request)) {
            resp.setHeader("Cache-Control", "no-store");
            resp.setHeader("Pragma", "no-cache");
        }
        resp.setHeader("Content-Security-Policy",
                "default-src 'self'; base-uri 'self'; object-src 'none'; "
              + "frame-ancestors 'self'; form-action 'self'; "
              + "img-src 'self' data:; style-src 'self' 'unsafe-inline'; "
              + "script-src 'self' 'unsafe-inline'; font-src 'self'; connect-src 'self'");
        chain.doFilter(request, response);
    }

    private boolean isStatic(ServletRequest request) {
        if (!(request instanceof HttpServletRequest)) return false;
        String path = ((HttpServletRequest) request).getRequestURI();
        return path != null && (path.endsWith(".css") || path.endsWith(".js")
                || path.endsWith(".png") || path.endsWith(".jpg")
                || path.endsWith(".jpeg") || path.endsWith(".gif")
                || path.endsWith(".svg") || path.endsWith(".ico")
                || path.endsWith(".woff") || path.endsWith(".woff2"));
    }

    @Override
    public void destroy() {
    }
}
