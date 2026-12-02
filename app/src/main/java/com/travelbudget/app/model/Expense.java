package com.travelbudget.app.model;

/**
 * TravelBudget - Expense Data Model
 * @author Yash Parmar
 */
public class Expense {

    public static final String SPLIT_EQUAL = "equal";
    public static final String SPLIT_CUSTOM = "custom";
    public static final String SPLIT_PERSONAL = "personal";

    public static final String REVIEW_PENDING = "pending";
    public static final String REVIEW_REVIEWED = "reviewed";
    public static final String REVIEW_FLAGGED = "flagged";

    public static final String PAY_CASH = "Cash";
    public static final String PAY_UPI = "UPI";
    public static final String PAY_CARD = "Card";

    private long id;
    private long tripId;
    private long categoryId;
    private long amountPaise;
    private long dateTime;
    private String place;
    private String notes;
    private String paymentMethod = PAY_UPI;
    private long payerMemberId;       // 0 if personal trip
    private String splitType = SPLIT_PERSONAL;
    private String reviewStatus = REVIEW_PENDING;
    private long createdAt;

    // Joined display fields (populated from DB queries)
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private String payerName;
    private String tripName;
    private String receiptPath;
    private int participantCount;

    public Expense() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTripId() { return tripId; }
    public void setTripId(long tripId) { this.tripId = tripId; }

    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }

    public long getAmountPaise() { return amountPaise; }
    public void setAmountPaise(long amountPaise) { this.amountPaise = amountPaise; }

    public long getDateTime() { return dateTime; }
    public void setDateTime(long dateTime) { this.dateTime = dateTime; }

    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public long getPayerMemberId() { return payerMemberId; }
    public void setPayerMemberId(long payerMemberId) { this.payerMemberId = payerMemberId; }

    public String getSplitType() { return splitType; }
    public void setSplitType(String splitType) { this.splitType = splitType; }

    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getCategoryIcon() { return categoryIcon; }
    public void setCategoryIcon(String categoryIcon) { this.categoryIcon = categoryIcon; }

    public String getCategoryColor() { return categoryColor; }
    public void setCategoryColor(String categoryColor) { this.categoryColor = categoryColor; }

    public String getPayerName() { return payerName; }
    public void setPayerName(String payerName) { this.payerName = payerName; }

    public String getTripName() { return tripName; }
    public void setTripName(String tripName) { this.tripName = tripName; }

    public String getReceiptPath() { return receiptPath; }
    public void setReceiptPath(String receiptPath) { this.receiptPath = receiptPath; }

    public int getParticipantCount() { return participantCount; }
    public void setParticipantCount(int participantCount) { this.participantCount = participantCount; }
}