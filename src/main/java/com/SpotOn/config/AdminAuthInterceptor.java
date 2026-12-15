package com.SpotOn.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Blocks pages and APIs that belong to the manager area unless the request
 * has a manager session (isAdmin = true). The login page and login POST stay
 * open. Without this, the /api/admin APIs returned user data to anyone.
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        HttpSession session = request.getSession(false);
        Object isAdmin = session != null ? session.getAttribute("isAdmin") : null;

        if (Boolean.TRUE.equals(isAdmin)) {
            return true;
        }

        if (request.getRequestURI().startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"success\":false,\"message\":\"Manager login required\"}");
        } else {
            response.sendRedirect("/admin/login");
        }
        return false;
    }
}
