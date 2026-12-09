package com.ems.servlet;

import com.ems.util.DBConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Displays live MySQL JDBC connectivity verification diagnostics. */
@WebServlet("/db-status")
public class DbStatusServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("dbStatus", DBConnection.testConnection());
        req.setAttribute("pageTitle", "MySQL JDBC Status — EventPulse");
        req.getRequestDispatcher("/WEB-INF/jsp/db-status.jsp").forward(req, res);
    }
}
