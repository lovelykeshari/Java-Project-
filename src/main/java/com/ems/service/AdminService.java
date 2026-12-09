package com.ems.service;

import com.ems.dao.EventDAO;
import com.ems.dao.UserDAO;
import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.EventStatus;
import com.ems.model.NotFoundException;
import com.ems.model.Role;
import com.ems.model.User;
import com.ems.model.ValidationException;
import com.ems.util.ActivityLog;
import com.ems.util.ValidationUtil;

import java.util.List;

/** Admin operations: user administration and event approval workflow. */
public class AdminService {
    private final UserDAO userDAO;
    private final EventDAO eventDAO;
    private final UserService userService;

    public AdminService(UserDAO userDAO, EventDAO eventDAO, UserService userService) {
        this.userDAO = userDAO;
        this.eventDAO = eventDAO;
        this.userService = userService;
    }

    public List<User> listUsers(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        return userDAO.findAllUsers();
    }

    public User createUser(User actor, String name, String email, String password, Role role, String city) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        return userService.createAccount(name, email, password, role, city);
    }

    public User updateUser(User actor, int id, String name, String email, Role role) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        User old = userDAO.findUser(id).orElseThrow(() -> new NotFoundException("User not found: " + id));
        if (actor.getId() == id && role != null && role != Role.ADMIN) {
            throw new ValidationException("You cannot change your own role.");
        }
        ValidationUtil.maxLength(name, 100, "Name");
        ValidationUtil.maxLength(email, 150, "Email");

        String finalName = (name == null || name.isBlank()) ? old.getName() : name.trim();
        String finalEmail = (email == null || email.isBlank()) ? old.getEmail() : ValidationUtil.email(email);
        Role finalRole = (role == null) ? old.getRole() : role;

        User updated = User.create(id, finalName, finalEmail, old.getPasswordHash(), finalRole);
        updated.setCity(old.getCity());
        updated.setPreferences(old.getPreferences());
        updated.setStatus(old.getStatus());
        userDAO.updateUser(updated);
        ActivityLog.record("Admin " + actor.getEmail() + " updated user #" + id);
        return updated;
    }

    public void deleteUser(User actor, int id) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        if (actor.getId() == id) {
            throw new ValidationException("You cannot delete your own account.");
        }
        userDAO.deleteUser(id);
        ActivityLog.record("Admin " + actor.getEmail() + " deleted user #" + id);
    }

    public List<Event> allEvents(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        return eventDAO.findAllEvents();
    }

    public List<Event> pendingEvents(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        return eventDAO.findByStatus(EventStatus.PENDING);
    }

    public Event decideEvent(User actor, int eventId, boolean approve) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        Event event = eventDAO.findEvent(eventId)
                .orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        event.setStatus(approve ? EventStatus.APPROVED : EventStatus.REJECTED);
        eventDAO.updateEvent(event);
        ActivityLog.record("Event #" + eventId + " " + event.getStatus() + " by " + actor.getEmail());
        return event;
    }
}
