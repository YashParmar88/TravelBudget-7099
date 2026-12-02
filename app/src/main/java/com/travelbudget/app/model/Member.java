package com.travelbudget.app.model;

/**
 * TravelBudget - Group Member Data Model
 * @author Yash Parmar
 */
public class Member {

    private long id;
    private long tripId;
    private String name;
    private String color = "#2563EB";
    private boolean organizer;

    // Calculated group summary fields (in paise)
    private long paidPaise;
    private long sharePaise;

    public Member() {
    }

    public Member(String name, String color, boolean organizer) {
        this.name = name;
        this.color = color;
        this.organizer = organizer;
    }

    public String getInitial() {
        if (name == null || name.trim().isEmpty()) {
            return "?";
        }
        return name.trim().substring(0, 1).toUpperCase();
    }

    /**
     * Net balance = Total Paid - Total Share
     * Positive = Gets back, Negative = Owes
     */
    public long getNetPaise() {
        return paidPaise - sharePaise;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTripId() { return tripId; }
    public void setTripId(long tripId) { this.tripId = tripId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public boolean isOrganizer() { return organizer; }
    public void setOrganizer(boolean organizer) { this.organizer = organizer; }

    public long getPaidPaise() { return paidPaise; }
    public void setPaidPaise(long paidPaise) { this.paidPaise = paidPaise; }

    public long getSharePaise() { return sharePaise; }
    public void setSharePaise(long sharePaise) { this.sharePaise = sharePaise; }
}