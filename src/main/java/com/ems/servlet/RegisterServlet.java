package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.Role;
import com.ems.util.AppContext;
import com.ems.util.DBConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Handles public user self-registration for Attendee and Organizer accounts. */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("pageTitle", "Register — EventPulse");
        req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        DBConnection.ConnectionStatus dbStatus = (DBConnection.ConnectionStatus) req.getAttribute("dbStatus");
        if (dbStatus == null || !dbStatus.connected()) {
            req.setAttribute("errorMessage", "Cannot register: MySQL database is not connected.");
            doGet(req, res);
            return;
        }

        AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
        try {
            Role role = Role.valueOf(req.getParameter("role"));
            app.userService.selfRegister(
                    req.getParameter("name"),
                    req.getParameter("email"),
                    req.getParameter("password"),
                    role,
                    req.getParameter("city")
            );
            req.getSession(true).setAttribute("flashSuccess", "Account created successfully. Please sign in.");
            res.sendRedirect(req.getContextPath() + "/login");
        } catch (IllegalArgumentException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("errorMessage", "Invalid role selected.");
            doGet(req, res);
        } catch (EMSException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("errorMessage", e.getMessage());
            doGet(req, res);
        }
    }
}
