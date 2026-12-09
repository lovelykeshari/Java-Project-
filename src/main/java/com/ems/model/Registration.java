package com.ems.model;

import java.time.LocalDateTime;

/** Attendee event registration mapped to the registrations table. */
public record Registration(
        int id,
        int eventId,
        int attendeeId,
        Integer ticketId,
        int quantity,
        double totalAmount,
        String status,
        LocalDateTime registeredAt) {

    public Registration(int id, int eventId, int attendeeId, LocalDateTime registeredAt, String status) {
        this(id, eventId, attendeeId, null, 1, 0.0, status, registeredAt);
    }
}
