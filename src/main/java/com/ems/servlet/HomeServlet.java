package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.util.AppContext;
import com.ems.util.DBConnection;
import com.ems.util.PrototypeData;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** Renders the EventPulse Home landing page. */
@WebServlet("")
public class HomeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        DBConnection.ConnectionStatus dbStatus = (DBConnection.ConnectionStatus) req.getAttribute("dbStatus");
        if (dbStatus == null) {
            dbStatus = DBConnection.testConnection();
            req.setAttribute("dbStatus", dbStatus);
        }

        boolean usingSampleData = true;
        List<Event> featured = PrototypeData.approvedEvents();

        if (dbStatus.connected()) {
            AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
            try {
                List<Event> live = app.attendeeService.browseApprovedUpcoming();
                if (!live.isEmpty()) {
                    featured = live.size() > 3 ? live.subList(0, 3) : live;
                    usingSampleData = false;
                }
            } catch (EMSException ignored) {
                // Fall back to sample notice if schema tables are not yet populated.
            }
        }

        req.setAttribute("pageTitle", "EventPulse — Online Event Management System");
        req.setAttribute("activePage", "home");
        req.setAttribute("usingSampleData", usingSampleData);
        req.setAttribute("featuredEvents", featured);
        req.getRequestDispatcher("/WEB-INF/jsp/index.jsp").forward(req, res);
    }
}
