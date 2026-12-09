package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.User;
import com.ems.util.AppContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Handles authenticated Organizer POST actions (event creation). */
@WebServlet("/organizer/create")
public class OrganizerActionServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User actor = (User) req.getAttribute("currentUser");
        AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
        try {
            Event created = app.organizerService.createEvent(
                    actor,
                    req.getParameter("title"),
                    req.getParameter("category"),
                    req.getParameter("description"),
                    LocalDate.parse(req.getParameter("date")),
                    LocalTime.parse(req.getParameter("time")),
                    req.getParameter("venue"),
                    req.getParameter("city")
            );
            req.getSession().setAttribute("flashSuccess",
                    "Event '" + created.getTitle() + "' submitted (" + created.getStatus() + ").");
        } catch (DateTimeParseException | EMSException e) {
            req.getSession().setAttribute("flashSuccess", "Could not create event: " + e.getMessage());
        }
        res.sendRedirect(req.getContextPath() + "/organizer/dashboard");
    }
}
