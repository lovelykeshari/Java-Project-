package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.User;
import com.ems.util.AppContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Handles authenticated Attendee POST actions (event registration). */
@WebServlet("/attendee/register")
public class AttendeeActionServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User actor = (User) req.getAttribute("currentUser");
        AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
        String eventIdRaw = req.getParameter("eventId");
        try {
            int eventId = Integer.parseInt(eventIdRaw);
            app.attendeeService.registerForEvent(actor, eventId);
            req.getSession().setAttribute("flashSuccess", "Successfully registered for event #" + eventId + ".");
        } catch (NumberFormatException | EMSException e) {
            req.getSession().setAttribute("flashSuccess", "Registration error: " + e.getMessage());
        }
        res.sendRedirect(req.getContextPath() + "/events/details?id=" + (eventIdRaw == null ? "" : eventIdRaw));
    }
}
