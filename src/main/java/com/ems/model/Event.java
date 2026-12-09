package com.ems.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** Event domain entity mapped to the events table. */
public class Event {
    private int id;
    private final int organizerId;
    private String title;
    private String category = "General";
    private String description;
    private LocalDate date;
    private LocalTime time;
    private String venue;
    private String city = "";
    private EventStatus status;

    public Event(int id, int organizerId, String title, String description,
                 LocalDate date, LocalTime time, String venue, EventStatus status) {
        this(id, organizerId, title, "General", description, date, time, venue, "", status);
    }

    public Event(int id, int organizerId, String title, String category, String description,
                 LocalDate date, LocalTime time, String venue, String city, EventStatus status) {
        this.id = id;
        this.organizerId = organizerId;
        this.title = title;
        this.category = (category == null || category.isBlank()) ? "General" : category;
        this.description = description == null ? "" : description;
        this.date = date;
        this.time = time;
        this.venue = venue;
        this.city = city == null ? "" : city;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getOrganizerId() {
        return organizerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = (category == null || category.isBlank()) ? "General" : category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getTime() {
        return time;
    }

    public void setTime(LocalTime time) {
        this.time = time;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city == null ? "" : city;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public boolean isUpcoming() {
        return date != null && !date.isBefore(LocalDate.now());
    }

    @Override
    public String toString() {
        return String.format("#%-3d %-28s %s %s  %-18s [%s]", id, title, date, time, venue, status);
    }
}
