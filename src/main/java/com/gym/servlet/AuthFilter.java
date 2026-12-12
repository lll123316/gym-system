package com.gym.servlet;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 登录校验过滤器
 * 拦截所有需要登录的页面与接口，未登录访问时：
 *  - 页面请求跳转到登录页
 *  - AJAX / 接口请求返回 401，由前端统一跳转登录
 * 放行白名单：登录、注册、静态资源、登录页、注册页。
 */
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (path == null || path.isEmpty()) path = "/";

        // 已登录：按角色做接口级保护后放行
        Object username = request.getSession().getAttribute("username");
        if (username != null && !username.toString().trim().isEmpty()) {
            String role = String.valueOf(request.getSession().getAttribute("role"));
            if (role == null || role.trim().isEmpty() || "null".equals(role)) role = "staff";
            String method = request.getMethod();
            boolean write = "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method);
            // 旧接口：退款仅店长；教练/会籍仅允许排课相关写操作（会籍另可新增/编辑会员）
            if (write && path.startsWith("/api/")) {
                boolean deny = false;
                if ("/api/orders/refund".equals(path) && !"admin".equals(role)) deny = true;
                if (("coach".equals(role) || "consultant".equals(role)) && !path.startsWith("/api/bookings")
                        && !("consultant".equals(role) && ("/api/member/add".equals(path) || "/api/member/update".equals(path)))) {
                    deny = true;
                }
                if (deny) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().print("{\"success\":false,\"error\":\"当前账号无此操作权限\"}");
                    return;
                }
            }
            chain.doFilter(request, response);
            return;
        }

        // 白名单：登录、注册、静态资源
        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        // AJAX / 接口请求返回 401
        if (path.startsWith("/api/") || path.startsWith("/api2/") || isAjax(request)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().print("{\"success\":false,\"error\":\"未登录或登录已过期，请重新登录\",\"unauthorized\":true}");
            return;
        }

        // 页面请求跳转登录页
        response.sendRedirect(contextPath + "/login");
    }

    /**
     * 无需登录即可访问的路径
     */
    private boolean isPublicPath(String path) {
        // 自助注册已关闭：账号由店长在后台创建
        if ("/login".equals(path) || "/login.jsp".equals(path)) return true;
        // 静态资源
        if (path.startsWith("/css/") || path.startsWith("/js/")
                || path.startsWith("/images/") || path.startsWith("/img/")
                || path.startsWith("/favicon.ico")) {
            return true;
        }
        return false;
    }

    private boolean isAjax(HttpServletRequest request) {
        String xrw = request.getHeader("X-Requested-With");
        return "XMLHttpRequest".equalsIgnoreCase(xrw);
    }

    @Override
    public void destroy() {
    }
}
