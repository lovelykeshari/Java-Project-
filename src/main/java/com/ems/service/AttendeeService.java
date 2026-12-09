package com.ems.service;

import com.ems.dao.EventDAO;
import com.ems.dao.RegistrationDAO;
import com.ems.dao.TicketDAO;
import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.EventStatus;
import com.ems.model.NotFoundException;
import com.ems.model.Registration;
import com.ems.model.Role;
import com.ems.model.Ticket;
import com.ems.model.User;
import com.ems.model.ValidationException;
import com.ems.util.ActivityLog;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Attendee operations: browsing approved events, viewing details, and registering. */
public class AttendeeService {
    private final EventDAO eventDAO;
    private final TicketDAO ticketDAO;
    private final RegistrationDAO registrationDAO;
    private final UserService userService;

    public AttendeeService(EventDAO eventDAO, TicketDAO ticketDAO,
                           RegistrationDAO registrationDAO, UserService userService) {
        this.eventDAO = eventDAO;
        this.ticketDAO = ticketDAO;
        this.registrationDAO = registrationDAO;
        this.userService = userService;
    }

    public List<Event> browseApprovedUpcoming() throws EMSException {
        return eventDAO.findByStatus(EventStatus.APPROVED).stream()
                .filter(Event::isUpcoming)
                .sorted(Comparator.comparing(Event::getDate))
                .toList();
    }

    public Optional<Event> viewApprovedEvent(int eventId) throws EMSException {
        Optional<Event> found = eventDAO.findEvent(eventId);
        if (found.isPresent() && found.get().getStatus() == EventStatus.APPROVED) {
            return found;
        }
        return Optional.empty();
    }

    public List<Ticket> ticketsForEvent(int eventId) throws EMSException {
        return ticketDAO.findTicketsForEvent(eventId);
    }

    public Registration registerForEvent(User actor, int eventId) throws EMSException {
        UserService.requireRole(actor, Role.ATTENDEE);
        Event event = eventDAO.findEvent(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        if (event.getStatus() != EventStatus.APPROVED || !event.isUpcoming()) {
            throw new ValidationException("Event is not open for registration.");
        }
        Registration saved = registrationDAO.addRegistration(
                new Registration(0, eventId, actor.getId(), LocalDateTime.now(), "REGISTERED"));
        ActivityLog.record(actor.getEmail() + " registered for event #" + eventId);
        return saved;
    }

    public List<Registration> registrationHistory(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ATTENDEE);
        return registrationDAO.findByAttendee(actor.getId());
    }

    public void updateProfile(User actor, String name, String city, String preferences) throws EMSException {
        userService.updateProfile(actor, name, city, preferences);
    }
}
