package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.Registration;
import com.ems.model.Role;
import com.ems.model.User;
import com.ems.util.AppContext;
import com.ems.util.DBConnection;
import com.ems.util.PrototypeData;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Renders the Admin, Organizer, and Attendee dashboards. */
@WebServlet(urlPatterns = {"/dashboard", "/admin/dashboard", "/organizer/dashboard", "/attendee/dashboard"})
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String path = req.getServletPath();
        User currentUser = (User) req.getAttribute("currentUser");
        if ("/dashboard".equals(path)) {
            if (currentUser == null) {
                res.sendRedirect(req.getContextPath() + "/login");
                return;
            }
            String target = switch (currentUser.getRole()) {
                case ADMIN -> "/admin/dashboard";
                case ORGANIZER -> "/organizer/dashboard";
                case ATTENDEE -> "/attendee/dashboard";
            };
            res.sendRedirect(req.getContextPath() + target);
            return;
        }

        DBConnection.ConnectionStatus dbStatus = (DBConnection.ConnectionStatus) req.getAttribute("dbStatus");
        boolean dbConnected = dbStatus != null && dbStatus.connected();
        AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);

        switch (path) {
            case "/admin/dashboard" -> renderAdmin(req, res, dbConnected, app);
            case "/organizer/dashboard" -> renderOrganizer(req, res, dbConnected, app, currentUser);
            case "/attendee/dashboard" -> renderAttendee(req, res, dbConnected, app, currentUser);
            default -> res.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void renderAdmin(HttpServletRequest req, HttpServletResponse res, boolean dbConnected, AppContext app)
            throws ServletException, IOException {
        boolean usingSampleData = true;
        List<Event> events = PrototypeData.allEvents();
        List<User> users = PrototypeData.users();
        Map<String, Object> metrics = PrototypeData.adminMetrics();

        if (dbConnected && app != null) {
            try {
                List<Event> liveEvents = app.eventDAO.findAllEvents();
                List<User> liveUsers = app.userDAO.findAllUsers();
                if (!liveUsers.isEmpty() || !liveEvents.isEmpty()) {
                    events = liveEvents;
                    users = liveUsers;
                    metrics = app.statsService.systemMetrics();
                    usingSampleData = false;
                }
            } catch (EMSException ignored) {
                // Keep prototype data if DB schema isn't ready.
            }
        }

        req.setAttribute("pageTitle", "Admin Dashboard — EventPulse");
        req.setAttribute("activePage", "admin");
        req.setAttribute("usingSampleData", usingSampleData);
        req.setAttribute("events", events);
        req.setAttribute("users", users);
        req.setAttribute("metrics", metrics);
        req.getRequestDispatcher("/WEB-INF/jsp/admin-dashboard.jsp").forward(req, res);
    }

    private void renderOrganizer(HttpServletRequest req, HttpServletResponse res, boolean dbConnected,
                                 AppContext app, User currentUser) throws ServletException, IOException {
        boolean usingSampleData = true;
        List<Event> events = PrototypeData.allEvents().stream().filter(e -> e.getOrganizerId() == 2).toList();
        Map<String, Object> metrics = PrototypeData.organizerMetrics();

        if (dbConnected && app != null && currentUser != null && currentUser.getRole() == Role.ORGANIZER) {
            try {
                events = app.organizerService.myEvents(currentUser);
                metrics = app.statsService.organizerMetrics(currentUser);
                usingSampleData = false;
            } catch (EMSException ignored) {
                // Keep prototype data if DB query fails.
            }
        }

        req.setAttribute("pageTitle", "Organizer Dashboard — EventPulse");
        req.setAttribute("activePage", "organizer");
        req.setAttribute("usingSampleData", usingSampleData);
        req.setAttribute("events", events);
        req.setAttribute("metrics", metrics);
        req.getRequestDispatcher("/WEB-INF/jsp/organizer-dashboard.jsp").forward(req, res);
    }

    private void renderAttendee(HttpServletRequest req, HttpServletResponse res, boolean dbConnected,
                                AppContext app, User currentUser) throws ServletException, IOException {
        boolean usingSampleData = true;
        List<Registration> registrations = PrototypeData.registrations();
        List<Event> recommended = PrototypeData.approvedEvents();
        Map<Integer, String> eventNames = PrototypeData.eventNamesMap();

        if (dbConnected && app != null) {
            try {
                List<Event> liveApproved = app.attendeeService.browseApprovedUpcoming();
                if (!liveApproved.isEmpty()) {
                    recommended = liveApproved;
                    Map<Integer, String> liveNames = new LinkedHashMap<>();
                    for (Event e : app.eventDAO.findAllEvents()) {
                        liveNames.put(e.getId(), e.getTitle());
                    }
                    eventNames = liveNames;
                    if (currentUser != null && currentUser.getRole() == Role.ATTENDEE) {
                        registrations = app.attendeeService.registrationHistory(currentUser);
                        usingSampleData = false;
                    }
                }
            } catch (EMSException ignored) {
                // Keep prototype data if DB query fails.
            }
        }

        req.setAttribute("pageTitle", "Attendee Dashboard — EventPulse");
        req.setAttribute("activePage", "attendee");
        req.setAttribute("usingSampleData", usingSampleData);
        req.setAttribute("registrations", registrations);
        req.setAttribute("recommendedEvents", recommended);
        req.setAttribute("eventNames", eventNames);
        req.getRequestDispatcher("/WEB-INF/jsp/attendee-dashboard.jsp").forward(req, res);
    }
}
