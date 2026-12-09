package com.ems.model;

/** Abstract base domain entity for all system users. */
public abstract class User {
    private int id;
    private String name;
    private String email;
    private String passwordHash;
    private final Role role;
    private String city = "";
    private String preferences = "";
    private String status = "ACTIVE";

    protected User(int id, String name, String email, String passwordHash, Role role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /** Factory method that instantiates the concrete subclass for a given role. */
    public static User create(int id, String name, String email, String passwordHash, Role role) {
        return switch (role) {
            case ADMIN -> new Admin(id, name, email, passwordHash);
            case ORGANIZER -> new Organizer(id, name, email, passwordHash);
            case ATTENDEE -> new Attendee(id, name, email, passwordHash);
        };
    }

    public abstract String getDashboardTitle();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city == null ? "" : city;
    }

    public String getPreferences() {
        return preferences;
    }

    public void setPreferences(String preferences) {
        this.preferences = preferences == null ? "" : preferences;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = (status == null || status.isBlank()) ? "ACTIVE" : status;
    }

    @Override
    public String toString() {
        return String.format("#%d %s <%s> [%s]", id, name, email, role);
    }
}
