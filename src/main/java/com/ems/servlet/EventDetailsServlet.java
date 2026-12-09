package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.Ticket;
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
import java.util.Optional;

/** Displays detailed event metadata, ticket tiers, and registration form. */
@WebServlet("/events/details")
public class EventDetailsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        int eventId = parseId(req.getParameter("id"));
        DBConnection.ConnectionStatus dbStatus = (DBConnection.ConnectionStatus) req.getAttribute("dbStatus");
        boolean usingSampleData = true;
        Event event = null;
        List<Ticket> tickets = List.of();

        if (dbStatus != null && dbStatus.connected() && eventId > 0) {
            AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
            try {
                Optional<Event> found = app.eventDAO.findEvent(eventId);
                if (found.isPresent()) {
                    event = found.get();
                    tickets = app.ticketDAO.findTicketsForEvent(eventId);
                    usingSampleData = false;
                }
            } catch (EMSException ignored) {
                // Fall back cleanly if query fails.
            }
        }

        if (event == null && eventId > 0) {
            Optional<Event> sample = PrototypeData.findEvent(eventId);
            if (sample.isPresent()) {
                event = sample.get();
                tickets = PrototypeData.ticketsForEvent(eventId);
            }
        }

        if (event == null) {
            res.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }

        req.setAttribute("pageTitle", event != null ? event.getTitle() + " — EventPulse" : "Event Not Found");
        req.setAttribute("activePage", "events");
        req.setAttribute("usingSampleData", usingSampleData);
        req.setAttribute("event", event);
        req.setAttribute("tickets", tickets);
        req.getRequestDispatcher("/WEB-INF/jsp/event-details.jsp").forward(req, res);
    }

    private static int parseId(String raw) {
        try {
            return raw == null ? -1 : Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
