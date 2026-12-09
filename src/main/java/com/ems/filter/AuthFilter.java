package com.ems.filter;

import com.ems.model.EMSException;
import com.ems.model.Role;
import com.ems.model.User;
import com.ems.util.AppContext;
import com.ems.util.DBConnection;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Hydrates live JDBC status and current session user, and enforces role-based access control
 * on all protected state-changing endpoints.
 */
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getServletPath() == null ? "" : req.getServletPath();

        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }

        DBConnection.ConnectionStatus dbStatus = DBConnection.testConnection();
        req.setAttribute("dbStatus", dbStatus);

        AppContext app = (AppContext) req.getServletContext().getAttribute(AppContext.ATTR);
        HttpSession session = req.getSession(false);
        User currentUser = null;

        if (session != null && session.getAttribute("userId") instanceof Integer userId && dbStatus.connected() && app != null) {
            try {
                currentUser = app.userDAO.findUser(userId).orElse(null);
            } catch (EMSException ignored) {
                currentUser = null;
            }
            if (currentUser == null) {
                session.invalidate();
            } else {
                session.setAttribute("authUser", currentUser);
            }
        }

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            Role requiredRole = requiredRoleForPost(path);
            if (requiredRole != null) {
                if (currentUser == null) {
                    res.sendRedirect(req.getContextPath() + "/login");
                    return;
                }
                if (currentUser.getRole() != requiredRole) {
                    res.sendError(HttpServletResponse.SC_FORBIDDEN, "You are not authorized to perform this action.");
                    return;
                }
            }
        }

        req.setAttribute("currentUser", currentUser);
        chain.doFilter(request, response);
    }

    private static Role requiredRoleForPost(String path) {
        if (path.startsWith("/admin/")) {
            return Role.ADMIN;
        }
        if (path.startsWith("/organizer/")) {
            return Role.ORGANIZER;
        }
        if (path.startsWith("/attendee/")) {
            return Role.ATTENDEE;
        }
        return null;
    }
}
