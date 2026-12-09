package com.ems;

import com.ems.dao.EventDAO;
import com.ems.dao.RegistrationDAO;
import com.ems.dao.TicketDAO;
import com.ems.dao.UserDAO;
import com.ems.filter.AuthFilter;
import com.ems.model.AccessDeniedException;
import com.ems.model.Event;
import com.ems.model.EventStatus;
import com.ems.model.Registration;
import com.ems.model.Role;
import com.ems.model.User;
import com.ems.model.ValidationException;
import com.ems.service.AdminService;
import com.ems.service.AttendeeService;
import com.ems.service.OrganizerService;
import com.ems.service.UserService;
import com.ems.util.PasswordUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccessControlAndServiceTest {

    @Test
    void selfRegistrationRejectsAdminRole() {
        UserDAO userDAO = mock(UserDAO.class);
        UserService userService = new UserService(userDAO);
        assertThrows(AccessDeniedException.class,
                () -> userService.selfRegister("Evil", "evil@test.com", "Password123!", Role.ADMIN, "Delhi"));
    }

    @Test
    void organizerCreateAndAdminApprovalFlow() throws Exception {
        UserDAO userDAO = mock(UserDAO.class);
        EventDAO eventDAO = mock(EventDAO.class);
        TicketDAO ticketDAO = mock(TicketDAO.class);
        RegistrationDAO regDAO = mock(RegistrationDAO.class);

        when(eventDAO.addEvent(any(Event.class))).thenAnswer(inv -> {
            Event e = inv.getArgument(0);
            e.setId(10);
            return e;
        });

        User org = User.create(2, "Olivia", "org@test.com", PasswordUtil.hash("Pass1234!"), Role.ORGANIZER);
        User admin = User.create(1, "Admin", "admin@test.com", PasswordUtil.hash("Pass1234!"), Role.ADMIN);

        OrganizerService organizerService = new OrganizerService(eventDAO, ticketDAO, regDAO);
        Event created = organizerService.createEvent(
                org, "Tech Summit", "Technology", "Java sessions",
                LocalDate.now().plusDays(10), LocalTime.of(10, 0), "Hall 1", "Delhi");
        assertEquals(EventStatus.PENDING, created.getStatus());

        when(eventDAO.findEvent(10)).thenReturn(Optional.of(created));
        AdminService adminService = new AdminService(userDAO, eventDAO, new UserService(userDAO));
        Event approved = adminService.decideEvent(admin, 10, true);
        assertEquals(EventStatus.APPROVED, approved.getStatus());
    }

    @Test
    void attendeeCannotPerformAdminActionsAndDuplicateRegistrationThrows() throws Exception {
        UserDAO userDAO = mock(UserDAO.class);
        EventDAO eventDAO = mock(EventDAO.class);
        TicketDAO ticketDAO = mock(TicketDAO.class);
        RegistrationDAO regDAO = mock(RegistrationDAO.class);

        User attendee = User.create(4, "Arjun", "att@test.com", PasswordUtil.hash("Pass1234!"), Role.ATTENDEE);
        AdminService adminService = new AdminService(userDAO, eventDAO, new UserService(userDAO));
        assertThrows(AccessDeniedException.class, () -> adminService.listUsers(attendee));

        Event openEvent = new Event(1, 2, "Summit", "Tech", "Desc",
                LocalDate.now().plusDays(5), LocalTime.of(10, 0), "Hall", "Delhi", EventStatus.APPROVED);
        when(eventDAO.findEvent(1)).thenReturn(Optional.of(openEvent));
        when(regDAO.addRegistration(any(Registration.class)))
                .thenReturn(new Registration(1, 1, 4, LocalDateTime.now(), "REGISTERED"))
                .thenThrow(new ValidationException("Attendee is already registered for this event."));

        AttendeeService attendeeService = new AttendeeService(eventDAO, ticketDAO, regDAO, new UserService(userDAO));
        assertNotNull(attendeeService.registerForEvent(attendee, 1));
        assertThrows(ValidationException.class, () -> attendeeService.registerForEvent(attendee, 1));
    }

    @Test
    void authFilterRedirectsUnauthenticatedAdminPost() throws Exception {
        AuthFilter filter = new AuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getServletPath()).thenReturn("/admin/decide");
        when(req.getMethod()).thenReturn("POST");
        when(req.getContextPath()).thenReturn("/online-event-management");
        when(req.getServletContext()).thenReturn(mock(jakarta.servlet.ServletContext.class));
        when(req.getSession(false)).thenReturn(null);

        filter.doFilter(req, res, chain);

        verify(res).sendRedirect("/online-event-management/login");
        verify(chain, never()).doFilter(Mockito.any(), Mockito.any());
    }
}
