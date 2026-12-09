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

/** Displays the approved events catalog page. */
@WebServlet("/events")
public class EventsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        DBConnection.ConnectionStatus dbStatus = (DBConnection.ConnectionStatus) req.getAttribute("dbStatus");
        boolean usingSampleData = true;
        List<Event> events = PrototypeData.approvedEvents();

        if (dbStatus != null && dbStatus.connected()) {
            AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
            try {
                List<Event> live = app.attendeeService.browseApprovedUpcoming();
                if (!live.isEmpty()) {
                    events = live;
                    usingSampleData = false;
                }
            } catch (EMSException ignored) {
                // Keep prototype fallback with explicit UI indicator if DB query fails.
            }
        }

        req.setAttribute("pageTitle", "Events — EventPulse");
        req.setAttribute("activePage", "events");
        req.setAttribute("usingSampleData", usingSampleData);
        req.setAttribute("events", events);
        req.getRequestDispatcher("/WEB-INF/jsp/events.jsp").forward(req, res);
    }
}
