package com.ems.service;

import com.ems.dao.EventDAO;
import com.ems.dao.RegistrationDAO;
import com.ems.dao.TicketDAO;
import com.ems.dao.UserDAO;
import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.EventStatus;
import com.ems.model.Registration;
import com.ems.model.Ticket;
import com.ems.model.User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** System and organizer summary statistics calculated from DAO data. */
public class StatsService {
    private final UserDAO userDAO;
    private final EventDAO eventDAO;
    private final TicketDAO ticketDAO;
    private final RegistrationDAO registrationDAO;

    public StatsService(UserDAO userDAO, EventDAO eventDAO, TicketDAO ticketDAO, RegistrationDAO registrationDAO) {
        this.userDAO = userDAO;
        this.eventDAO = eventDAO;
        this.ticketDAO = ticketDAO;
        this.registrationDAO = registrationDAO;
    }

    public Map<String, Object> systemMetrics() throws EMSException {
        List<User> users = userDAO.findAllUsers();
        List<Event> events = eventDAO.findAllEvents();
        List<Registration> registrations = registrationDAO.findAllRegistrations();

        int ticketsSold = 0;
        for (Event e : events) {
            for (Ticket t : ticketDAO.findTicketsForEvent(e.getId())) {
                ticketsSold += t.getSold();
            }
        }
        double totalRevenue = registrations.stream().mapToDouble(Registration::totalAmount).sum();

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalUsers", users.size());
        metrics.put("totalEvents", events.size());
        metrics.put("pendingEvents", events.stream().filter(e -> e.getStatus() == EventStatus.PENDING).count());
        metrics.put("approvedEvents", events.stream().filter(e -> e.getStatus() == EventStatus.APPROVED).count());
        metrics.put("rejectedEvents", events.stream().filter(e -> e.getStatus() == EventStatus.REJECTED).count());
        metrics.put("totalRegistrations", registrations.size());
        metrics.put("ticketsSold", ticketsSold);
        metrics.put("totalRevenue", totalRevenue);
        return metrics;
    }

    public Map<String, Object> organizerMetrics(User organizer) throws EMSException {
        List<Event> mine = eventDAO.findByOrganizer(organizer.getId());
        int totalRegs = 0;
        int totalTickets = 0;
        double totalRevenue = 0.0;

        for (Event e : mine) {
            List<Registration> regs = registrationDAO.findByEvent(e.getId());
            totalRegs += regs.size();
            totalRevenue += regs.stream().mapToDouble(Registration::totalAmount).sum();
            for (Ticket t : ticketDAO.findTicketsForEvent(e.getId())) {
                totalTickets += t.getSold();
            }
        }

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("myEventCount", mine.size());
        metrics.put("myRegistrations", totalRegs);
        metrics.put("myTicketsSold", totalTickets);
        metrics.put("myRevenue", totalRevenue);
        return metrics;
    }
}
