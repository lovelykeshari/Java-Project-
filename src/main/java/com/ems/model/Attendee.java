package com.ems.model;

/** Event attendee account. */
public class Attendee extends User {
    public Attendee(int id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash, Role.ATTENDEE);
    }

    @Override
    public String getDashboardTitle() {
        return "Attendee Dashboard";
    }
}
