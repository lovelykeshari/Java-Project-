package com.ems.util;

import com.ems.dao.EventDAO;
import com.ems.dao.JdbcEventDAO;
import com.ems.dao.JdbcRegistrationDAO;
import com.ems.dao.JdbcTicketDAO;
import com.ems.dao.JdbcUserDAO;
import com.ems.dao.RegistrationDAO;
import com.ems.dao.TicketDAO;
import com.ems.dao.UserDAO;
import com.ems.service.AdminService;
import com.ems.service.AttendeeService;
import com.ems.service.OrganizerService;
import com.ems.service.StatsService;
import com.ems.service.UserService;

import java.time.Duration;

/** Application-scoped dependency container stored in ServletContext. */
public final class AppContext {
    public static final String ATTR = "emsAppContext";

    public final UserDAO userDAO = new JdbcUserDAO();
    public final EventDAO eventDAO = new JdbcEventDAO();
    public final TicketDAO ticketDAO = new JdbcTicketDAO();
    public final RegistrationDAO registrationDAO = new JdbcRegistrationDAO();

    public final UserService userService = new UserService(userDAO);
    public final AdminService adminService = new AdminService(userDAO, eventDAO, userService);
    public final OrganizerService organizerService = new OrganizerService(eventDAO, ticketDAO, registrationDAO);
    public final AttendeeService attendeeService = new AttendeeService(eventDAO, ticketDAO, registrationDAO, userService);
    public final StatsService statsService = new StatsService(userDAO, eventDAO, ticketDAO, registrationDAO);
    public final LoginThrottle loginThrottle = new LoginThrottle(5, Duration.ofMinutes(5));
}
