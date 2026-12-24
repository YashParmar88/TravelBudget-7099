package com.travelbudget.app.model;

/**
 * TravelBudget - Generated PDF Report Metadata Model
 * @author Yash Parmar
 */
public class ReportItem {

    private long id;
    private long tripId;
    private String tripName;
    private String dateRangeText;
    private String fileName;
    private String filePath;
    private long totalAmountPaise;
    private long createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTripId() { return tripId; }
    public void setTripId(long tripId) { this.tripId = tripId; }

    public String getTripName() { return tripName; }
    public void setTripName(String tripName) { this.tripName = tripName; }

    public String getDateRangeText() { return dateRangeText; }
    public void setDateRangeText(String dateRangeText) { this.dateRangeText = dateRangeText; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public long getTotalAmountPaise() { return totalAmountPaise; }
    public void setTotalAmountPaise(long totalAmountPaise) { this.totalAmountPaise = totalAmountPaise; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}