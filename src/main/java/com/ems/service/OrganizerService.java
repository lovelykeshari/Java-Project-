package com.ems.service;

import com.ems.dao.EventDAO;
import com.ems.dao.RegistrationDAO;
import com.ems.dao.TicketDAO;
import com.ems.model.AccessDeniedException;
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
import com.ems.util.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

/** Organizer operations: event creation/management, tickets, and attendee lists. */
public class OrganizerService {
    private final EventDAO eventDAO;
    private final TicketDAO ticketDAO;
    private final RegistrationDAO registrationDAO;

    public OrganizerService(EventDAO eventDAO, TicketDAO ticketDAO, RegistrationDAO registrationDAO) {
        this.eventDAO = eventDAO;
        this.ticketDAO = ticketDAO;
        this.registrationDAO = registrationDAO;
    }

    public Event createEvent(User actor, String title, String category, String description,
                             LocalDate date, LocalTime time, String venue, String city) throws EMSException {
        UserService.requireRole(actor, Role.ORGANIZER);
        String validTitle = ValidationUtil.required(title, "Title");
        String validVenue = ValidationUtil.required(venue, "Venue");
        String cleanDesc = description == null ? "" : description.trim();
        checkLengths(validTitle, cleanDesc, validVenue);
        if (date == null || time == null) {
            throw new ValidationException("Event date and time are required.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException("Event date cannot be in the past.");
        }
        Event created = eventDAO.addEvent(new Event(
                0, actor.getId(), validTitle, category, cleanDesc, date, time, validVenue, city, EventStatus.PENDING));
        ActivityLog.record("Event created: #" + created.getId() + " by " + actor.getEmail());
        return created;
    }

    public Event updateEvent(User actor, int eventId, String title, String description,
                             LocalDate date, LocalTime time, String venue) throws EMSException {
        Event event = ownedEvent(actor, eventId);
        checkLengths(title, description, venue);
        if (date != null && date.isBefore(LocalDate.now())) {
            throw new ValidationException("Date cannot be in the past.");
        }
        if (title != null && !title.isBlank()) {
            event.setTitle(title.trim());
        }
        if (description != null) {
            event.setDescription(description.trim());
        }
        if (date != null) {
            event.setDate(date);
        }
        if (time != null) {
            event.setTime(time);
        }
        if (venue != null && !venue.isBlank()) {
            event.setVenue(venue.trim());
        }
        if (event.getStatus() == EventStatus.REJECTED) {
            event.setStatus(EventStatus.PENDING);
        }
        eventDAO.updateEvent(event);
        return event;
    }

    public void deleteEvent(User actor, int eventId) throws EMSException {
        ownedEvent(actor, eventId);
        eventDAO.deleteEvent(eventId);
        ActivityLog.record("Event deleted: #" + eventId);
    }

    public List<Event> myEvents(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ORGANIZER);
        return eventDAO.findByOrganizer(actor.getId());
    }

    public List<Event> upcomingEvents(User actor) throws EMSException {
        return myEvents(actor).stream()
                .filter(Event::isUpcoming)
                .sorted(Comparator.comparing(Event::getDate))
                .toList();
    }

    public List<Registration> registrationsFor(User actor, int eventId) throws EMSException {
        ownedEvent(actor, eventId);
        return registrationDAO.findByEvent(eventId);
    }

    public Ticket createTicket(User actor, int eventId, String tierName, double price, int quantity) throws EMSException {
        ownedEvent(actor, eventId);
        ValidationUtil.nonNegative(price, "Price");
        if (quantity <= 0) {
            throw new ValidationException("Quantity must be greater than zero.");
        }
        Ticket ticket = ticketDAO.addTicket(new Ticket(0, eventId, tierName, price, quantity, 0, "AVAILABLE"));
        ActivityLog.record("Ticket #" + ticket.getId() + " created for event #" + eventId);
        return ticket;
    }

    public List<Ticket> ticketsFor(User actor, int eventId) throws EMSException {
        ownedEvent(actor, eventId);
        return ticketDAO.findTicketsForEvent(eventId);
    }

    private Event ownedEvent(User actor, int eventId) throws EMSException {
        UserService.requireRole(actor, Role.ORGANIZER);
        Event event = eventDAO.findEvent(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        if (event.getOrganizerId() != actor.getId()) {
            throw new AccessDeniedException("You do not own event #" + eventId);
        }
        return event;
    }

    private static void checkLengths(String title, String description, String venue) throws ValidationException {
        ValidationUtil.maxLength(title, 150, "Title");
        ValidationUtil.maxLength(description, 1000, "Description");
        ValidationUtil.maxLength(venue, 150, "Venue");
    }
}
