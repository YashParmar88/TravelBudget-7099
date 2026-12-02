package com.travelbudget.app.model;

import com.travelbudget.app.utils.DateUtils;

/**
 * TravelBudget - Trip Data Model
 * @author Yash Parmar
 */
public class Trip {

    public static final String TYPE_PERSONAL = "personal";
    public static final String TYPE_GROUP = "group";

    public static final String BUDGET_TOTAL = "total";
    public static final String BUDGET_PER_PERSON = "per_person";

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_COMPLETED = "completed";

    private long id;
    private String name;
    private String destination;
    private String type;          // personal | group
    private long startDate;       // epoch millis
    private long endDate;         // epoch millis
    private String budgetType;    // total | per_person
    private long budgetAmount;    // paise
    private int warnPercent = 80;
    private boolean warnExceeded = true;
    private String coverColor = "#2563EB";
    private String status = STATUS_ACTIVE;
    private boolean archived = false;
    private long createdAt;

    // Summary fields (populated from DB queries)
    private long spentPaise;
    private int memberCount;
    private int expenseCount;
    private int pendingSettlementCount;

    public Trip() {
    }

    public boolean isGroup() {
        return TYPE_GROUP.equalsIgnoreCase(type);
    }

    public boolean isCompleted() {
        return STATUS_COMPLETED.equalsIgnoreCase(status);
    }

    public int getDurationDays() {
        return DateUtils.getTripDurationDays(startDate, endDate);
    }

    /**
     * Returns effective total budget in paise (handles both Total and Per-Person budget modes)
     */
    public long getEffectiveTotalBudgetPaise() {
        if (isGroup() && BUDGET_PER_PERSON.equalsIgnoreCase(budgetType)) {
            return budgetAmount * Math.max(1, memberCount);
        }
        return budgetAmount;
    }

    public long getPerMemberBudgetPaise() {
        if (!isGroup()) {
            return budgetAmount;
        }
        if (BUDGET_PER_PERSON.equalsIgnoreCase(budgetType)) {
            return budgetAmount;
        }
        return budgetAmount / Math.max(1, memberCount);
    }

    public long getRemainingPaise() {
        return getEffectiveTotalBudgetPaise() - spentPaise;
    }

    public int getBudgetUsedPercent() {
        long total = getEffectiveTotalBudgetPaise();
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round((spentPaise * 100.0) / total);
    }

    // Getters & Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getStartDate() { return startDate; }
    public void setStartDate(long startDate) { this.startDate = startDate; }

    public long getEndDate() { return endDate; }
    public void setEndDate(long endDate) { this.endDate = endDate; }

    public String getBudgetType() { return budgetType; }
    public void setBudgetType(String budgetType) { this.budgetType = budgetType; }

    public long getBudgetAmount() { return budgetAmount; }
    public void setBudgetAmount(long budgetAmount) { this.budgetAmount = budgetAmount; }

    public int getWarnPercent() { return warnPercent; }
    public void setWarnPercent(int warnPercent) { this.warnPercent = warnPercent; }

    public boolean isWarnExceeded() { return warnExceeded; }
    public void setWarnExceeded(boolean warnExceeded) { this.warnExceeded = warnExceeded; }

    public String getCoverColor() { return coverColor; }
    public void setCoverColor(String coverColor) { this.coverColor = coverColor; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getSpentPaise() { return spentPaise; }
    public void setSpentPaise(long spentPaise) { this.spentPaise = spentPaise; }

    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }

    public int getExpenseCount() { return expenseCount; }
    public void setExpenseCount(int expenseCount) { this.expenseCount = expenseCount; }

    public int getPendingSettlementCount() { return pendingSettlementCount; }
    public void setPendingSettlementCount(int pendingSettlementCount) { this.pendingSettlementCount = pendingSettlementCount; }
}