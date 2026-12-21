package com.travelbudget.app.data.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.travelbudget.app.data.db.DbContract.Categories;
import com.travelbudget.app.data.db.DbContract.Expenses;
import com.travelbudget.app.data.db.DbContract.Trips;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TravelBudget - Analytics, Charts, Personal vs Group & Trip Comparison DAO
 * @author Yash Parmar
 */
public class AnalyticsDao {

    public static class CategorySpend {
        public String name;
        public String color;
        public long amountPaise;

        public CategorySpend(String name, String color, long amountPaise) {
            this.name = name;
            this.color = color;
            this.amountPaise = amountPaise;
        }
    }

    public static class DaySpend {
        public String label;
        public long amountPaise;

        public DaySpend(String label, long amountPaise) {
            this.label = label;
            this.amountPaise = amountPaise;
        }
    }

    public static class TripAnalytics {
        public long totalSpentPaise;
        public long budgetPaise;
        public int durationDays;
        public int daysPassed;
        public long dailyAvgPaise;
        public long projectedTotalPaise;
        public String highestDayLabel = "—";
        public long highestDayPaise;
        public long upiPaise;
        public long cashPaise;
        public long cardPaise;
        public final List<CategorySpend> categorySpends = new ArrayList<>();
        public final List<DaySpend> dailySpends = new ArrayList<>();
    }

    public static class CategoryCompare {
        public String categoryName;
        public long firstPaise;
        public long secondPaise;

        public CategoryCompare(String categoryName, long firstPaise, long secondPaise) {
            this.categoryName = categoryName;
            this.firstPaise = firstPaise;
            this.secondPaise = secondPaise;
        }
    }

    public static class PersonalVsGroupStats {
        public int personalTrips;
        public long personalTotalPaise;
        public long personalAvgPerDayPaise;
        public int groupTrips;
        public long groupTotalPaise;
        public long groupAvgPerDayPaise;
        public final List<CategoryCompare> byCategory = new ArrayList<>();
    }

    private final DatabaseHelper dbHelper;
    private final TripDao tripDao;
    private final ExpenseDao expenseDao;

    public AnalyticsDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.tripDao = new TripDao(context);
        this.expenseDao = new ExpenseDao(context);
    }

    public TripAnalytics getTripAnalytics(long tripId) {
        TripAnalytics res = new TripAnalytics();
        Trip trip = tripDao.getTripById(tripId);
        if (trip == null) return res;

        res.totalSpentPaise = trip.getSpentPaise();
        res.budgetPaise = trip.getEffectiveTotalBudgetPaise();
        res.durationDays = Math.max(1, trip.getDurationDays());
        res.daysPassed = trip.isCompleted()
                ? res.durationDays
                : Math.max(1, Math.min(res.durationDays,
                DateUtils.getDayNumber(trip.getStartDate(), System.currentTimeMillis())));
        res.dailyAvgPaise = res.totalSpentPaise / res.daysPassed;
        res.projectedTotalPaise = res.dailyAvgPaise * res.durationDays;

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // 1. Category Donut Data
        String catSql = "SELECT c." + Categories.COL_NAME + ", c." + Categories.COL_COLOR + ", SUM(e." + Expenses.COL_AMOUNT + ") AS total "
                + "FROM " + Expenses.TABLE + " e "
                + "INNER JOIN " + Categories.TABLE + " c ON e." + Expenses.COL_CATEGORY_ID + " = c." + Categories.COL_ID + " "
                + "WHERE e." + Expenses.COL_TRIP_ID + " = ? "
                + "GROUP BY c." + Categories.COL_ID + " ORDER BY total DESC";
        try (Cursor c = db.rawQuery(catSql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                res.categorySpends.add(new CategorySpend(c.getString(0), c.getString(1), c.getLong(2)));
            }
        }

        // 2. Payment Method Split
        String paySql = "SELECT " + Expenses.COL_PAYMENT_METHOD + ", SUM(" + Expenses.COL_AMOUNT + ") "
                + "FROM " + Expenses.TABLE + " WHERE " + Expenses.COL_TRIP_ID + " = ? "
                + "GROUP BY " + Expenses.COL_PAYMENT_METHOD;
        try (Cursor c = db.rawQuery(paySql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                String method = c.getString(0);
                long amt = c.getLong(1);
                if (Expense.PAY_UPI.equalsIgnoreCase(method)) res.upiPaise += amt;
                else if (Expense.PAY_CASH.equalsIgnoreCase(method)) res.cashPaise += amt;
                else res.cardPaise += amt;
            }
        }

        // 3. Daily Spending Bars (D1..DN)
        long[] daySums = new long[res.durationDays];
        List<Expense> all = expenseDao.getExpensesForTrip(tripId);
        for (Expense e : all) {
            int dayIdx = DateUtils.getDayNumber(trip.getStartDate(), e.getDateTime()) - 1;
            if (dayIdx >= 0 && dayIdx < res.durationDays) {
                daySums[dayIdx] += e.getAmountPaise();
            }
        }

        long maxDayAmt = -1L;
        for (int i = 0; i < res.durationDays; i++) {
            res.dailySpends.add(new DaySpend("D" + (i + 1), daySums[i]));
            if (daySums[i] > maxDayAmt && daySums[i] > 0) {
                maxDayAmt = daySums[i];
                res.highestDayLabel = "Day " + (i + 1);
                res.highestDayPaise = daySums[i];
            }
        }
        return res;
    }

    public PersonalVsGroupStats getPersonalVsGroupStats() {
        PersonalVsGroupStats stats = new PersonalVsGroupStats();
        List<Trip> trips = tripDao.getAllTrips(false);
        int pDays = 0;
        int gDays = 0;

        for (Trip t : trips) {
            int d = Math.max(1, t.getDurationDays());
            if (t.isGroup()) {
                stats.groupTrips++;
                stats.groupTotalPaise += t.getSpentPaise();
                gDays += d;
            } else {
                stats.personalTrips++;
                stats.personalTotalPaise += t.getSpentPaise();
                pDays += d;
            }
        }

        stats.personalAvgPerDayPaise = pDays > 0 ? (stats.personalTotalPaise / pDays) : 0L;
        stats.groupAvgPerDayPaise = gDays > 0 ? (stats.groupTotalPaise / gDays) : 0L;

        // Category breakdown Personal vs Group
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT c." + Categories.COL_NAME + ", t." + Trips.COL_TYPE + ", SUM(e." + Expenses.COL_AMOUNT + ") AS total "
                + "FROM " + Expenses.TABLE + " e "
                + "INNER JOIN " + Trips.TABLE + " t ON e." + Expenses.COL_TRIP_ID + " = t." + Trips.COL_ID + " "
                + "INNER JOIN " + Categories.TABLE + " c ON e." + Expenses.COL_CATEGORY_ID + " = c." + Categories.COL_ID + " "
                + "WHERE t." + Trips.COL_ARCHIVED + " = 0 "
                + "GROUP BY c." + Categories.COL_NAME + ", t." + Trips.COL_TYPE + " "
                + "ORDER BY total DESC";

        Map<String, CategoryCompare> map = new LinkedHashMap<>();
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String catName = c.getString(0);
                String type = c.getString(1);
                long amt = c.getLong(2);
                CategoryCompare cc = map.get(catName);
                if (cc == null) {
                    cc = new CategoryCompare(catName, 0L, 0L);
                    map.put(catName, cc);
                }
                if (Trip.TYPE_GROUP.equalsIgnoreCase(type)) cc.secondPaise += amt;
                else cc.firstPaise += amt;
            }
        }
        stats.byCategory.addAll(map.values());
        return stats;
    }

    /**
     * Groups categories into 4 comparison buckets (Petrol, Hotel, Food, Other) for Trip Comparison
     */
    public long[] getFourBucketSpend(long tripId) {
        // [0]=Petrol, [1]=Hotel, [2]=Food, [3]=Other
        long[] buckets = new long[4];
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT c." + Categories.COL_NAME + ", SUM(e." + Expenses.COL_AMOUNT + ") "
                + "FROM " + Expenses.TABLE + " e "
                + "INNER JOIN " + Categories.TABLE + " c ON e." + Expenses.COL_CATEGORY_ID + " = c." + Categories.COL_ID + " "
                + "WHERE e." + Expenses.COL_TRIP_ID + " = ? GROUP BY c." + Categories.COL_ID;
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                String nm = c.getString(0).toLowerCase();
                long amt = c.getLong(1);
                if (nm.contains("petrol") || nm.contains("fuel")) buckets[0] += amt;
                else if (nm.contains("hotel") || nm.contains("accommodation")) buckets[1] += amt;
                else if (nm.contains("tea") || nm.contains("breakfast") || nm.contains("lunch") || nm.contains("dinner") || nm.contains("food")) buckets[2] += amt;
                else buckets[3] += amt;
            }
        }
        return buckets;
    }
}