package com.travelbudget.app.model;

/**
 * TravelBudget - Receipt / Bill Photo Model (Joined with Expense info)
 * @author Yash Parmar
 */
public class ReceiptItem {

    private long id;
    private long expenseId;
    private long tripId;
    private String filePath;
    private long amountPaise;
    private long dateTime;
    private String categoryName;
    private String place;
    private String notes;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getExpenseId() { return expenseId; }
    public void setExpenseId(long expenseId) { this.expenseId = expenseId; }

    public long getTripId() { return tripId; }
    public void setTripId(long tripId) { this.tripId = tripId; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public long getAmountPaise() { return amountPaise; }
    public void setAmountPaise(long amountPaise) { this.amountPaise = amountPaise; }

    public long getDateTime() { return dateTime; }
    public void setDateTime(long dateTime) { this.dateTime = dateTime; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}