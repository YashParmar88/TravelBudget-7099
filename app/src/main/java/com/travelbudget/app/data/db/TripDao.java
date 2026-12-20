package com.travelbudget.app.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.travelbudget.app.data.db.DbContract.Categories;
import com.travelbudget.app.data.db.DbContract.ExpenseParticipants;
import com.travelbudget.app.data.db.DbContract.Expenses;
import com.travelbudget.app.data.db.DbContract.Members;
import com.travelbudget.app.data.db.DbContract.Receipts;
import com.travelbudget.app.data.db.DbContract.Settings;
import com.travelbudget.app.data.db.DbContract.Settlements;
import com.travelbudget.app.data.db.DbContract.Trips;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Base DAO for Settings, Categories, Trips & Members
 * @author Yash Parmar
 */
public class TripDao {

    private final DatabaseHelper dbHelper;

    public TripDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    // ==================== SETTINGS ====================

    public String getSetting(String key, String defaultValue) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + Settings.COL_VALUE + " FROM " + Settings.TABLE
                + " WHERE " + Settings.COL_KEY + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{key})) {
            if (c.moveToFirst()) {
                String val = c.getString(0);
                return val != null ? val : defaultValue;
            }
        }
        return defaultValue;
    }

    public void setSetting(String key, String value) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Settings.COL_KEY, key);
        cv.put(Settings.COL_VALUE, value);
        db.insertWithOnConflict(Settings.TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ==================== CATEGORIES ====================

    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT c.*, "
                + "(SELECT COUNT(*) FROM " + Expenses.TABLE + " e WHERE e." + Expenses.COL_CATEGORY_ID + " = c." + Categories.COL_ID + ") AS exp_count "
                + "FROM " + Categories.TABLE + " c "
                + "ORDER BY c." + Categories.COL_IS_DEFAULT + " DESC, c." + Categories.COL_ID + " ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                Category cat = new Category();
                cat.setId(c.getLong(c.getColumnIndexOrThrow(Categories.COL_ID)));
                cat.setName(c.getString(c.getColumnIndexOrThrow(Categories.COL_NAME)));
                cat.setIcon(c.getString(c.getColumnIndexOrThrow(Categories.COL_ICON)));
                cat.setColor(c.getString(c.getColumnIndexOrThrow(Categories.COL_COLOR)));
                cat.setDefault(c.getInt(c.getColumnIndexOrThrow(Categories.COL_IS_DEFAULT)) == 1);
                cat.setExpenseCount(c.getInt(c.getColumnIndexOrThrow("exp_count")));
                list.add(cat);
            }
        }
        return list;
    }

    public boolean categoryNameExists(String name, long excludeId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + Categories.TABLE
                + " WHERE LOWER(" + Categories.COL_NAME + ") = LOWER(?) AND " + Categories.COL_ID + " != ?";
        try (Cursor c = db.rawQuery(sql, new String[]{name.trim(), String.valueOf(excludeId)})) {
            if (c.moveToFirst()) return c.getInt(0) > 0;
        }
        return false;
    }

    public long insertCategory(Category cat) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Categories.COL_NAME, cat.getName().trim());
        cv.put(Categories.COL_ICON, cat.getIcon());
        cv.put(Categories.COL_COLOR, cat.getColor());
        cv.put(Categories.COL_IS_DEFAULT, 0);
        return db.insert(Categories.TABLE, null, cv);
    }

    public int updateCategory(Category cat) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Categories.COL_NAME, cat.getName().trim());
        cv.put(Categories.COL_ICON, cat.getIcon());
        cv.put(Categories.COL_COLOR, cat.getColor());
        return db.update(Categories.TABLE, cv,
                Categories.COL_ID + " = ? AND " + Categories.COL_IS_DEFAULT + " = 0",
                new String[]{String.valueOf(cat.getId())});
    }

    public void deleteCategoryAndMoveExpenses(long oldCategoryId, long targetCategoryId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(Expenses.COL_CATEGORY_ID, targetCategoryId);
            db.update(Expenses.TABLE, cv, Expenses.COL_CATEGORY_ID + " = ?",
                    new String[]{String.valueOf(oldCategoryId)});

            db.delete(Categories.TABLE,
                    Categories.COL_ID + " = ? AND " + Categories.COL_IS_DEFAULT + " = 0",
                    new String[]{String.valueOf(oldCategoryId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ==================== MEMBERS ====================

    public List<Member> getMembersByTrip(long tripId) {
        List<Member> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT * FROM " + Members.TABLE
                + " WHERE " + Members.COL_TRIP_ID + " = ?"
                + " ORDER BY " + Members.COL_IS_ORGANIZER + " DESC, " + Members.COL_ID + " ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                Member m = new Member();
                m.setId(c.getLong(c.getColumnIndexOrThrow(Members.COL_ID)));
                m.setTripId(c.getLong(c.getColumnIndexOrThrow(Members.COL_TRIP_ID)));
                m.setName(c.getString(c.getColumnIndexOrThrow(Members.COL_NAME)));
                m.setColor(c.getString(c.getColumnIndexOrThrow(Members.COL_COLOR)));
                m.setOrganizer(c.getInt(c.getColumnIndexOrThrow(Members.COL_IS_ORGANIZER)) == 1);
                list.add(m);
            }
        }
        return list;
    }

    public boolean memberHasExpenses(long memberId) {
        if (memberId <= 0) return false;
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql1 = "SELECT COUNT(*) FROM " + Expenses.TABLE + " WHERE " + Expenses.COL_PAYER_MEMBER_ID + " = ?";
        try (Cursor c = db.rawQuery(sql1, new String[]{String.valueOf(memberId)})) {
            if (c.moveToFirst() && c.getInt(0) > 0) return true;
        }
        String sql2 = "SELECT COUNT(*) FROM " + ExpenseParticipants.TABLE + " WHERE " + ExpenseParticipants.COL_MEMBER_ID + " = ?";
        try (Cursor c = db.rawQuery(sql2, new String[]{String.valueOf(memberId)})) {
            if (c.moveToFirst() && c.getInt(0) > 0) return true;
        }
        return false;
    }

    public long insertSingleMember(long tripId, Member m) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Members.COL_TRIP_ID, tripId);
        cv.put(Members.COL_NAME, m.getName().trim());
        cv.put(Members.COL_COLOR, m.getColor());
        cv.put(Members.COL_IS_ORGANIZER, m.isOrganizer() ? 1 : 0);
        return db.insert(Members.TABLE, null, cv);
    }

    public int updateSingleMember(Member m) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Members.COL_NAME, m.getName().trim());
        cv.put(Members.COL_COLOR, m.getColor());
        cv.put(Members.COL_IS_ORGANIZER, m.isOrganizer() ? 1 : 0);
        return db.update(Members.TABLE, cv, Members.COL_ID + " = ?",
                new String[]{String.valueOf(m.getId())});
    }

    public int deleteSingleMember(long memberId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Members.TABLE, Members.COL_ID + " = ?",
                new String[]{String.valueOf(memberId)});
    }

    public boolean memberNameExists(long tripId, String name, long excludeMemberId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + Members.TABLE
                + " WHERE " + Members.COL_TRIP_ID + " = ? AND LOWER(" + Members.COL_NAME + ") = LOWER(?) AND " + Members.COL_ID + " != ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId), name.trim(), String.valueOf(excludeMemberId)})) {
            if (c.moveToFirst()) return c.getInt(0) > 0;
        }
        return false;
    }

    // ==================== TRIP CHECKLIST COUNTS ====================

    public int getLinkedBillsCountForTrip(long tripId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(DISTINCT r." + Receipts.COL_EXPENSE_ID + ") "
                + "FROM " + Receipts.TABLE + " r "
                + "INNER JOIN " + Expenses.TABLE + " e ON r." + Receipts.COL_EXPENSE_ID + " = e." + Expenses.COL_ID + " "
                + "WHERE e." + Expenses.COL_TRIP_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    public int getFlaggedExpenseCountForTrip(long tripId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + Expenses.TABLE
                + " WHERE " + Expenses.COL_TRIP_ID + " = ? AND " + Expenses.COL_REVIEW_STATUS + " = 'flagged'";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    // ==================== TRIPS CRUD ====================

    public long insertTrip(Trip trip, List<Member> members) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long tripId = -1L;
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(Trips.COL_NAME, trip.getName());
            cv.put(Trips.COL_DESTINATION, trip.getDestination());
            cv.put(Trips.COL_TYPE, trip.getType());
            cv.put(Trips.COL_START_DATE, trip.getStartDate());
            cv.put(Trips.COL_END_DATE, trip.getEndDate());
            cv.put(Trips.COL_BUDGET_TYPE, trip.getBudgetType());
            cv.put(Trips.COL_BUDGET_AMOUNT, trip.getBudgetAmount());
            cv.put(Trips.COL_WARN_PERCENT, trip.getWarnPercent());
            cv.put(Trips.COL_WARN_EXCEEDED, trip.isWarnExceeded() ? 1 : 0);
            cv.put(Trips.COL_COVER_COLOR, trip.getCoverColor());
            cv.put(Trips.COL_STATUS, trip.getStatus());
            cv.put(Trips.COL_ARCHIVED, trip.isArchived() ? 1 : 0);
            cv.put(Trips.COL_CREATED_AT, trip.getCreatedAt() > 0 ? trip.getCreatedAt() : System.currentTimeMillis());

            tripId = db.insertOrThrow(Trips.TABLE, null, cv);

            if (members != null && !members.isEmpty()) {
                for (Member m : members) {
                    ContentValues mcv = new ContentValues();
                    mcv.put(Members.COL_TRIP_ID, tripId);
                    mcv.put(Members.COL_NAME, m.getName().trim());
                    mcv.put(Members.COL_COLOR, m.getColor());
                    mcv.put(Members.COL_IS_ORGANIZER, m.isOrganizer() ? 1 : 0);
                    db.insertOrThrow(Members.TABLE, null, mcv);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return tripId;
    }

    public void saveEditedTrip(Trip trip, List<Member> members, List<Long> deletedMemberIds) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(Trips.COL_NAME, trip.getName());
            cv.put(Trips.COL_DESTINATION, trip.getDestination());
            cv.put(Trips.COL_START_DATE, trip.getStartDate());
            cv.put(Trips.COL_END_DATE, trip.getEndDate());
            cv.put(Trips.COL_BUDGET_TYPE, trip.getBudgetType());
            cv.put(Trips.COL_BUDGET_AMOUNT, trip.getBudgetAmount());
            cv.put(Trips.COL_WARN_PERCENT, trip.getWarnPercent());
            cv.put(Trips.COL_WARN_EXCEEDED, trip.isWarnExceeded() ? 1 : 0);
            cv.put(Trips.COL_COVER_COLOR, trip.getCoverColor());
            db.update(Trips.TABLE, cv, Trips.COL_ID + " = ?", new String[]{String.valueOf(trip.getId())});

            if (deletedMemberIds != null) {
                for (Long delId : deletedMemberIds) {
                    db.delete(Members.TABLE, Members.COL_ID + " = ?", new String[]{String.valueOf(delId)});
                }
            }

            if (trip.isGroup() && members != null) {
                for (Member m : members) {
                    ContentValues mcv = new ContentValues();
                    mcv.put(Members.COL_TRIP_ID, trip.getId());
                    mcv.put(Members.COL_NAME, m.getName().trim());
                    mcv.put(Members.COL_COLOR, m.getColor());
                    mcv.put(Members.COL_IS_ORGANIZER, m.isOrganizer() ? 1 : 0);

                    if (m.getId() > 0) {
                        db.update(Members.TABLE, mcv, Members.COL_ID + " = ?",
                                new String[]{String.valueOf(m.getId())});
                    } else {
                        db.insertOrThrow(Members.TABLE, null, mcv);
                    }
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public int updateTripBudget(long tripId, String budgetType, long budgetAmountPaise,
                                int warnPercent, boolean warnExceeded) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Trips.COL_BUDGET_TYPE, budgetType);
        cv.put(Trips.COL_BUDGET_AMOUNT, budgetAmountPaise);
        cv.put(Trips.COL_WARN_PERCENT, warnPercent);
        cv.put(Trips.COL_WARN_EXCEEDED, warnExceeded ? 1 : 0);
        return db.update(Trips.TABLE, cv, Trips.COL_ID + " = ?",
                new String[]{String.valueOf(tripId)});
    }

    public int setTripArchived(long tripId, boolean archived) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Trips.COL_ARCHIVED, archived ? 1 : 0);
        return db.update(Trips.TABLE, cv, Trips.COL_ID + " = ?",
                new String[]{String.valueOf(tripId)});
    }

    public int setTripStatus(long tripId, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Trips.COL_STATUS, status);
        return db.update(Trips.TABLE, cv, Trips.COL_ID + " = ?",
                new String[]{String.valueOf(tripId)});
    }

    public int deleteTrip(long tripId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(Trips.TABLE, Trips.COL_ID + " = ?",
                new String[]{String.valueOf(tripId)});
    }

    public Trip getTripById(long tripId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = buildTripSelectQuery() + " WHERE t." + Trips.COL_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            if (c.moveToFirst()) {
                return mapTrip(c);
            }
        }
        return null;
    }

    public List<Trip> getAllTrips(boolean onlyArchived) {
        List<Trip> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = buildTripSelectQuery()
                + " WHERE t." + Trips.COL_ARCHIVED + " = ?"
                + " ORDER BY t." + Trips.COL_CREATED_AT + " DESC";
        try (Cursor c = db.rawQuery(sql, new String[]{onlyArchived ? "1" : "0"})) {
            while (c.moveToNext()) {
                list.add(mapTrip(c));
            }
        }
        return list;
    }

    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String tripSql = "SELECT "
                + "COUNT(*) AS total_trips, "
                + "COALESCE(SUM(CASE WHEN " + Trips.COL_STATUS + " = 'active' THEN 1 ELSE 0 END), 0) AS active_count, "
                + "COALESCE(SUM(CASE WHEN " + Trips.COL_STATUS + " = 'completed' THEN 1 ELSE 0 END), 0) AS completed_count "
                + "FROM " + Trips.TABLE + " WHERE " + Trips.COL_ARCHIVED + " = 0";

        try (Cursor c = db.rawQuery(tripSql, null)) {
            if (c.moveToFirst()) {
                stats.totalTrips = c.getInt(0);
                stats.activeTrips = c.getInt(1);
                stats.completedTrips = c.getInt(2);
            }
        }

        String totalSpendSql = "SELECT COALESCE(SUM(e." + Expenses.COL_AMOUNT + "), 0) "
                + "FROM " + Expenses.TABLE + " e "
                + "INNER JOIN " + Trips.TABLE + " t ON e." + Expenses.COL_TRIP_ID + " = t." + Trips.COL_ID + " "
                + "WHERE t." + Trips.COL_ARCHIVED + " = 0";
        try (Cursor c = db.rawQuery(totalSpendSql, null)) {
            if (c.moveToFirst()) {
                stats.totalSpentPaise = c.getLong(0);
            }
        }

        long monthStart = DateUtils.getStartOfCurrentMonth();
        long monthEnd = DateUtils.getEndOfCurrentMonth();
        String monthSql = "SELECT COALESCE(SUM(e." + Expenses.COL_AMOUNT + "), 0) "
                + "FROM " + Expenses.TABLE + " e "
                + "INNER JOIN " + Trips.TABLE + " t ON e." + Expenses.COL_TRIP_ID + " = t." + Trips.COL_ID + " "
                + "WHERE t." + Trips.COL_ARCHIVED + " = 0 "
                + "AND e." + Expenses.COL_DATE_TIME + " BETWEEN ? AND ?";
        try (Cursor c = db.rawQuery(monthSql, new String[]{String.valueOf(monthStart), String.valueOf(monthEnd)})) {
            if (c.moveToFirst()) {
                stats.thisMonthSpentPaise = c.getLong(0);
            }
        }

        if (stats.totalTrips > 0) {
            stats.avgPerTripPaise = stats.totalSpentPaise / stats.totalTrips;
        }
        return stats;
    }

    private String buildTripSelectQuery() {
        return "SELECT t.*, "
                + "COALESCE((SELECT SUM(e." + Expenses.COL_AMOUNT + ") FROM " + Expenses.TABLE + " e WHERE e." + Expenses.COL_TRIP_ID + " = t." + Trips.COL_ID + "), 0) AS spent_paise, "
                + "(SELECT COUNT(*) FROM " + Members.TABLE + " m WHERE m." + Members.COL_TRIP_ID + " = t." + Trips.COL_ID + ") AS member_count, "
                + "(SELECT COUNT(*) FROM " + Expenses.TABLE + " e WHERE e." + Expenses.COL_TRIP_ID + " = t." + Trips.COL_ID + ") AS expense_count, "
                + "(SELECT COUNT(*) FROM " + Settlements.TABLE + " s WHERE s." + Settlements.COL_TRIP_ID + " = t." + Trips.COL_ID + " AND s." + Settlements.COL_STATUS + " = 'pending') AS pending_settlements "
                + "FROM " + Trips.TABLE + " t";
    }

    private Trip mapTrip(Cursor c) {
        Trip t = new Trip();
        t.setId(c.getLong(c.getColumnIndexOrThrow(Trips.COL_ID)));
        t.setName(c.getString(c.getColumnIndexOrThrow(Trips.COL_NAME)));
        t.setDestination(c.getString(c.getColumnIndexOrThrow(Trips.COL_DESTINATION)));
        t.setType(c.getString(c.getColumnIndexOrThrow(Trips.COL_TYPE)));
        t.setStartDate(c.getLong(c.getColumnIndexOrThrow(Trips.COL_START_DATE)));
        t.setEndDate(c.getLong(c.getColumnIndexOrThrow(Trips.COL_END_DATE)));
        t.setBudgetType(c.getString(c.getColumnIndexOrThrow(Trips.COL_BUDGET_TYPE)));
        t.setBudgetAmount(c.getLong(c.getColumnIndexOrThrow(Trips.COL_BUDGET_AMOUNT)));
        t.setWarnPercent(c.getInt(c.getColumnIndexOrThrow(Trips.COL_WARN_PERCENT)));
        t.setWarnExceeded(c.getInt(c.getColumnIndexOrThrow(Trips.COL_WARN_EXCEEDED)) == 1);
        t.setCoverColor(c.getString(c.getColumnIndexOrThrow(Trips.COL_COVER_COLOR)));
        t.setStatus(c.getString(c.getColumnIndexOrThrow(Trips.COL_STATUS)));
        t.setArchived(c.getInt(c.getColumnIndexOrThrow(Trips.COL_ARCHIVED)) == 1);
        t.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(Trips.COL_CREATED_AT)));
        t.setSpentPaise(c.getLong(c.getColumnIndexOrThrow("spent_paise")));
        t.setMemberCount(c.getInt(c.getColumnIndexOrThrow("member_count")));
        t.setExpenseCount(c.getInt(c.getColumnIndexOrThrow("expense_count")));
        t.setPendingSettlementCount(c.getInt(c.getColumnIndexOrThrow("pending_settlements")));
        return t;
    }

    public static class DashboardStats {
        public int totalTrips;
        public int activeTrips;
        public int completedTrips;
        public long totalSpentPaise;
        public long thisMonthSpentPaise;
        public long avgPerTripPaise;
    }
}