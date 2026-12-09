package com.ems.servlet;

import com.ems.model.EMSException;
import com.ems.model.User;
import com.ems.util.AppContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Handles authenticated Admin POST actions (event approval/rejection). */
@WebServlet("/admin/decide")
public class AdminActionServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User actor = (User) req.getAttribute("currentUser");
        AppContext app = (AppContext) getServletContext().getAttribute(AppContext.ATTR);
        try {
            int eventId = Integer.parseInt(req.getParameter("eventId"));
            boolean approve = "approve".equalsIgnoreCase(req.getParameter("decision"));
            app.adminService.decideEvent(actor, eventId, approve);
            req.getSession().setAttribute("flashSuccess",
                    "Event #" + eventId + (approve ? " approved." : " rejected."));
        } catch (NumberFormatException | EMSException e) {
            req.getSession().setAttribute("flashSuccess", "Action failed: " + e.getMessage());
        }
        res.sendRedirect(req.getContextPath() + "/admin/dashboard");
    }
}
