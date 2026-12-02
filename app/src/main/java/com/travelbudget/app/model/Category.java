package com.travelbudget.app.model;

/**
 * TravelBudget - Expense Category Data Model
 * @author Yash Parmar
 */
public class Category {

    private long id;
    private String name;
    private String icon;
    private String color;
    private boolean isDefault;

    // Optional count for Categories management screen
    private int expenseCount;

    public Category() {
    }

    public Category(long id, String name, String icon, String color, boolean isDefault) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.isDefault = isDefault;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }

    public int getExpenseCount() { return expenseCount; }
    public void setExpenseCount(int expenseCount) { this.expenseCount = expenseCount; }
}