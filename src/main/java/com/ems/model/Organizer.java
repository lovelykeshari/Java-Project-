package com.ems.model;

/** Event organizer account. */
public class Organizer extends User {
    public Organizer(int id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash, Role.ORGANIZER);
    }

    @Override
    public String getDashboardTitle() {
        return "Event Organizer Dashboard";
    }
}
