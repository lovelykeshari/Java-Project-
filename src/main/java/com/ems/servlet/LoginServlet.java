package com.ems.servlet;

import com.ems.model.AuthException;
import com.ems.model.EMSException;
import com.ems.model.User;
import com.ems.util.AppContext;
import com.ems.util.CsrfUtil;
import com.ems.util.DBConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Locale;

/** Handles login view and PBKDF2 authentication with session regeneration. */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("pageTitle", "Login — EventPulse");
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        DBConnection.ConnectionStatus dbStatus = (DBConnection.ConnectionStatus) req.getAttribute("dbStatus");
        if (dbStatus == null || !dbStatus.connected()) {
            req.setAttribute("errorMessage", "Cannot sign in: MySQL database is not connected.");
            doGet(req, res);
            return;
        }

        AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
        String email = req.getParameter("email") == null ? "" : req.getParameter("email").trim().toLowerCase(Locale.ROOT);
        String throttleKey = email + "|" + req.getRemoteAddr();

        if (app.loginThrottle.isLocked(throttleKey)) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            req.setAttribute("errorMessage", "Too many failed login attempts. Please wait a few minutes.");
            doGet(req, res);
            return;
        }

        try {
            User user = app.userService.login(email, req.getParameter("password"));
            app.loginThrottle.succeeded(throttleKey);

            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession newSession = req.getSession(true);
            newSession.setAttribute("userId", user.getId());
            newSession.setAttribute("authUser", user);
            newSession.setMaxInactiveInterval(30 * 60);
            CsrfUtil.token(newSession);

            String target = switch (user.getRole()) {
                case ADMIN -> "/admin/dashboard";
                case ORGANIZER -> "/organizer/dashboard";
                case ATTENDEE -> "/attendee/dashboard";
            };
            res.sendRedirect(req.getContextPath() + target);
        } catch (AuthException e) {
            app.loginThrottle.failed(throttleKey);
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            req.setAttribute("errorMessage", e.getMessage());
            doGet(req, res);
        } catch (EMSException e) {
            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            req.setAttribute("errorMessage", "Authentication could not be completed. Verify database schema.");
            doGet(req, res);
        }
    }
}
