package com.ems.util;

import com.ems.model.Event;
import com.ems.model.EventStatus;
import com.ems.model.Registration;
import com.ems.model.Role;
import com.ems.model.Ticket;
import com.ems.model.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Sample UI prototype dataset aligned with database/schema.sql.
 * Used strictly for Review 2 UI preview when MySQL is not connected.
 */
public final class PrototypeData {
    private PrototypeData() {
    }

    public static List<User> users() {
        User u1 = User.create(1, "System Admin", "admin@eventpulse.dev", "", Role.ADMIN);
        u1.setCity("Bengaluru");
        User u2 = User.create(2, "Olivia Organizer", "organizer@eventpulse.dev", "", Role.ORGANIZER);
        u2.setCity("Delhi");
        User u3 = User.create(3, "Rohan Verma", "rohan@eventpulse.dev", "", Role.ORGANIZER);
        u3.setCity("Mumbai");
        User u4 = User.create(4, "Arjun Attendee", "attendee@eventpulse.dev", "", Role.ATTENDEE);
        u4.setCity("Noida");
        User u5 = User.create(5, "Priya Sharma", "priya@eventpulse.dev", "", Role.ATTENDEE);
        u5.setCity("Pune");
        return List.of(u1, u2, u3, u4, u5);
    }

    public static List<Event> allEvents() {
        return List.of(
                new Event(1, 2, "Java & Cloud Engineering Summit 2027", "Technology",
                        "Deep-dive sessions on Java 17+, Jakarta EE, microservices, and cloud-native persistence with hands-on labs.",
                        LocalDate.now().plusDays(21), LocalTime.of(9, 30), "Convention Centre Hall A", "Bengaluru", EventStatus.APPROVED),
                new Event(2, 3, "Indie Resonance Music Festival", "Music & Arts",
                        "An evening showcase of live indie bands, acoustic sets, and interactive stage lighting.",
                        LocalDate.now().plusDays(35), LocalTime.of(18, 0), "City Amphitheatre", "Mumbai", EventStatus.APPROVED),
                new Event(3, 2, "Full-Stack UI/UX Design Workshop", "Workshop",
                        "Practical design systems workshop covering responsive layouts, accessibility, and modern CSS architecture.",
                        LocalDate.now().plusDays(14), LocalTime.of(11, 0), "Innovation Hub Studio 2", "Delhi", EventStatus.APPROVED),
                new Event(4, 2, "FinTech Founders Pitch Night", "Business",
                        "Early-stage startup founders pitch live to angel investors and product mentors.",
                        LocalDate.now().plusDays(28), LocalTime.of(17, 30), "Tech Park Auditorium", "Hyderabad", EventStatus.PENDING),
                new Event(5, 3, "Legacy Systems Expo", "Technology",
                        "Draft submission pending schedule confirmation from venue management.",
                        LocalDate.now().plusDays(45), LocalTime.of(10, 0), "Expo Grounds West", "Pune", EventStatus.REJECTED)
        );
    }

    public static List<Event> approvedEvents() {
        return allEvents().stream().filter(e -> e.getStatus() == EventStatus.APPROVED).toList();
    }

    public static Optional<Event> findEvent(int id) {
        return allEvents().stream().filter(e -> e.getId() == id).findFirst();
    }

    public static List<Ticket> ticketsForEvent(int eventId) {
        return switch (eventId) {
            case 1 -> List.of(
                    new Ticket(1, 1, "Standard Pass", 499.00, 150, 42, "AVAILABLE"),
                    new Ticket(2, 1, "VIP Workshop", 1299.00, 40, 18, "AVAILABLE"));
            case 2 -> List.of(
                    new Ticket(3, 2, "General Entry", 799.00, 300, 120, "AVAILABLE"),
                    new Ticket(4, 2, "Front Stage", 1499.00, 50, 50, "SOLD_OUT"));
            case 3 -> List.of(new Ticket(5, 3, "Workshop Seat", 299.00, 60, 24, "AVAILABLE"));
            case 4 -> List.of(new Ticket(6, 4, "Investor Pass", 999.00, 80, 0, "AVAILABLE"));
            default -> List.of();
        };
    }

    public static List<Registration> registrations() {
        return List.of(
                new Registration(1, 1, 4, 1, 1, 499.00, "REGISTERED", LocalDateTime.now().minusDays(3)),
                new Registration(2, 2, 4, 3, 2, 1598.00, "REGISTERED", LocalDateTime.now().minusDays(1))
        );
    }

    public static Map<Integer, String> eventNamesMap() {
        Map<Integer, String> map = new LinkedHashMap<>();
        for (Event e : allEvents()) {
            map.put(e.getId(), e.getTitle());
        }
        return map;
    }

    public static Map<String, Object> adminMetrics() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalUsers", 5);
        m.put("totalEvents", 5);
        m.put("approvedEvents", 3L);
        m.put("pendingEvents", 1L);
        m.put("rejectedEvents", 1L);
        m.put("totalRegistrations", 4);
        m.put("ticketsSold", 254);
        m.put("totalRevenue", 3695.00);
        return m;
    }

    public static Map<String, Object> organizerMetrics() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("myEventCount", 3);
        m.put("myRegistrations", 4);
        m.put("myTicketsSold", 84);
        m.put("myRevenue", 2097.00);
        return m;
    }
}
