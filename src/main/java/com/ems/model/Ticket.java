package com.ems.model;

/** Ticket tier and inventory entity mapped to the tickets table. */
public class Ticket {
    private int id;
    private final int eventId;
    private String tierName;
    private double price;
    private int quantity;
    private int sold;
    private String status;

    public Ticket(int id, int eventId, double price, int quantity, int sold) {
        this(id, eventId, "General Admission", price, quantity, sold,
                sold >= quantity ? "SOLD_OUT" : "AVAILABLE");
    }

    public Ticket(int id, int eventId, String tierName, double price, int quantity, int sold, String status) {
        this.id = id;
        this.eventId = eventId;
        this.tierName = (tierName == null || tierName.isBlank()) ? "General Admission" : tierName;
        this.price = price;
        this.quantity = quantity;
        this.sold = sold;
        this.status = (status == null || status.isBlank())
                ? (sold >= quantity ? "SOLD_OUT" : "AVAILABLE")
                : status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getEventId() {
        return eventId;
    }

    public String getTierName() {
        return tierName;
    }

    public void setTierName(String tierName) {
        this.tierName = tierName;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getSold() {
        return sold;
    }

    public void setSold(int sold) {
        this.sold = sold;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getAvailable() {
        return Math.max(0, quantity - sold);
    }

    @Override
    public String toString() {
        return String.format("Ticket #%d (%s) price=%.2f total=%d sold=%d available=%d",
                id, tierName, price, quantity, sold, getAvailable());
    }
}
