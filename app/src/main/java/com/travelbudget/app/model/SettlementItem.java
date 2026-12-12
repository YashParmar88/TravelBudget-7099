package com.travelbudget.app.model;

/**
 * TravelBudget - Settlement Transfer Model (Pending Suggestion or Recorded Payment)
 * @author Yash Parmar
 */
public class SettlementItem {

    private long id;              // >0 if saved in settlements table, 0 if pending greedy suggestion
    private long tripId;
    private long fromMemberId;
    private String fromName;
    private long toMemberId;
    private String toName;
    private long amountPaise;
    private String status;        // pending | settled
    private String method;        // UPI | Cash | Card
    private long paidDate;

    public SettlementItem() {
    }

    public SettlementItem(long id, long tripId, long fromMemberId, String fromName,
                          long toMemberId, String toName, long amountPaise,
                          String status, String method, long paidDate) {
        this.id = id;
        this.tripId = tripId;
        this.fromMemberId = fromMemberId;
        this.fromName = fromName;
        this.toMemberId = toMemberId;
        this.toName = toName;
        this.amountPaise = amountPaise;
        this.status = status;
        this.method = method;
        this.paidDate = paidDate;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTripId() { return tripId; }
    public void setTripId(long tripId) { this.tripId = tripId; }

    public long getFromMemberId() { return fromMemberId; }
    public void setFromMemberId(long fromMemberId) { this.fromMemberId = fromMemberId; }

    public String getFromName() { return fromName; }
    public void setFromName(String fromName) { this.fromName = fromName; }

    public long getToMemberId() { return toMemberId; }
    public void setToMemberId(long toMemberId) { this.toMemberId = toMemberId; }

    public String getToName() { return toName; }
    public void setToName(String toName) { this.toName = toName; }

    public long getAmountPaise() { return amountPaise; }
    public void setAmountPaise(long amountPaise) { this.amountPaise = amountPaise; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public long getPaidDate() { return paidDate; }
    public void setPaidDate(long paidDate) { this.paidDate = paidDate; }
}