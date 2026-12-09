package com.ems.service;

import com.ems.dao.UserDAO;
import com.ems.model.AccessDeniedException;
import com.ems.model.AuthException;
import com.ems.model.EMSException;
import com.ems.model.Role;
import com.ems.model.User;
import com.ems.model.ValidationException;
import com.ems.util.ActivityLog;
import com.ems.util.PasswordUtil;
import com.ems.util.ValidationUtil;

/** Authentication, registration, and profile management service. */
public class UserService {
    private final UserDAO userDAO;

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public static void requireRole(User actor, Role role) throws AccessDeniedException {
        if (actor == null || actor.getRole() != role) {
            throw new AccessDeniedException("Only " + role + " can perform this action.");
        }
    }

    /** Public registration only allows ATTENDEE or ORGANIZER roles. */
    public User selfRegister(String name, String email, String password, Role role, String city) throws EMSException {
        if (role == null || role == Role.ADMIN) {
            throw new AccessDeniedException("Admin accounts cannot be self-registered.");
        }
        return createAccount(name, email, password, role, city);
    }

    public User createAccount(String name, String email, String password, Role role, String city) throws EMSException {
        if (role == null) {
            throw new ValidationException("Role is required.");
        }
        String validName = ValidationUtil.required(name, "Name");
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new ValidationException("Password must be 8 to 128 characters.");
        }
        ValidationUtil.maxLength(validName, 100, "Name");
        String validEmail = ValidationUtil.email(email);
        ValidationUtil.maxLength(validEmail, 150, "Email");
        String cleanCity = city == null ? "" : city.trim();
        ValidationUtil.maxLength(cleanCity, 100, "City");

        User user = User.create(0, validName, validEmail, PasswordUtil.hash(password), role);
        user.setCity(cleanCity);
        userDAO.addUser(user);
        ActivityLog.record("User created: " + user);
        return user;
    }

    public User login(String email, String password) throws EMSException {
        String lookupEmail = email == null ? "" : email.trim();
        User user = userDAO.findUserByEmail(lookupEmail)
                .orElseThrow(() -> new AuthException("Invalid email or password."));
        if (!PasswordUtil.verify(password == null ? "" : password, user.getPasswordHash())) {
            throw new AuthException("Invalid email or password.");
        }
        ActivityLog.record("Login: " + user.getEmail());
        return user;
    }

    public void updateProfile(User actor, String name, String city, String preferences) throws EMSException {
        if (actor == null) {
            throw new AccessDeniedException("Authentication required.");
        }
        ValidationUtil.maxLength(name, 100, "Name");
        ValidationUtil.maxLength(city, 100, "City");
        ValidationUtil.maxLength(preferences, 255, "Preferences");

        if (name != null && !name.isBlank()) {
            actor.setName(name.trim());
        }
        if (city != null) {
            actor.setCity(city.trim());
        }
        if (preferences != null) {
            actor.setPreferences(preferences.trim());
        }
        userDAO.updateUser(actor);
        ActivityLog.record("Profile updated: " + actor.getEmail());
    }
}
