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
import com.travelbudget.app.data.db.DbContract.Trips;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Member;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - DAO for Expenses, Participant Shares & Member Summaries
 * @author Yash Parmar
 */
public class ExpenseDao {

    public static class ParticipantShare {
        public long memberId;
        public String memberName;
        public long sharePaise;

        public ParticipantShare(long memberId, String memberName, long sharePaise) {
            this.memberId = memberId;
            this.memberName = memberName;
            this.sharePaise = sharePaise;
        }
    }

    private final DatabaseHelper dbHelper;
    private final TripDao tripDao;

    public ExpenseDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.tripDao = new TripDao(context);
    }

    public long insertExpense(Expense exp, List<ParticipantShare> shares) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long expId = -1L;
        db.beginTransaction();
        try {
            ContentValues cv = buildExpenseValues(exp);
            cv.put(Expenses.COL_CREATED_AT, exp.getCreatedAt() > 0 ? exp.getCreatedAt() : System.currentTimeMillis());
            expId = db.insertOrThrow(Expenses.TABLE, null, cv);

            insertShares(db, expId, shares);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        tripDao.setSetting("last_payment_method", exp.getPaymentMethod());
        return expId;
    }

    public void updateExpense(Expense exp, List<ParticipantShare> shares) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = buildExpenseValues(exp);
            db.update(Expenses.TABLE, cv, Expenses.COL_ID + " = ?",
                    new String[]{String.valueOf(exp.getId())});

            db.delete(ExpenseParticipants.TABLE, ExpenseParticipants.COL_EXPENSE_ID + " = ?",
                    new String[]{String.valueOf(exp.getId())});
            insertShares(db, exp.getId(), shares);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        tripDao.setSetting("last_payment_method", exp.getPaymentMethod());
    }

    public void deleteExpense(long expenseId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(Expenses.TABLE, Expenses.COL_ID + " = ?",
                new String[]{String.valueOf(expenseId)});
    }

    public void updateReviewStatus(long expenseId, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Expenses.COL_REVIEW_STATUS, status);
        db.update(Expenses.TABLE, cv, Expenses.COL_ID + " = ?",
                new String[]{String.valueOf(expenseId)});
    }

    public Expense getExpenseById(long expenseId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseSelectQuery() + " WHERE e." + Expenses.COL_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(expenseId)})) {
            if (c.moveToFirst()) {
                return mapExpense(c);
            }
        }
        return null;
    }

    public List<Expense> getExpensesForTrip(long tripId) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseSelectQuery()
                + " WHERE e." + Expenses.COL_TRIP_ID + " = ?"
                + " ORDER BY e." + Expenses.COL_DATE_TIME + " DESC, e." + Expenses.COL_ID + " DESC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                list.add(mapExpense(c));
            }
        }
        return list;
    }

    public List<Expense> getAllExpensesForSearch() {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseSelectQuery()
                + " WHERE t." + Trips.COL_ARCHIVED + " = 0"
                + " ORDER BY e." + Expenses.COL_DATE_TIME + " DESC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                list.add(mapExpense(c));
            }
        }
        return list;
    }

    public List<Expense> getExpensesPaidByMember(long tripId, long memberId) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseSelectQuery()
                + " WHERE e." + Expenses.COL_TRIP_ID + " = ? AND e." + Expenses.COL_PAYER_MEMBER_ID + " = ?"
                + " ORDER BY e." + Expenses.COL_DATE_TIME + " DESC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId), String.valueOf(memberId)})) {
            while (c.moveToNext()) {
                list.add(mapExpense(c));
            }
        }
        return list;
    }

    public List<Expense> getExpensesByMemberParticipation(long tripId, long memberId, boolean onlyPersonal) {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String splitCond = onlyPersonal
                ? "e." + Expenses.COL_SPLIT_TYPE + " = 'personal'"
                : "e." + Expenses.COL_SPLIT_TYPE + " != 'personal'";
        String sql = baseSelectQuery()
                + " INNER JOIN " + ExpenseParticipants.TABLE + " ep ON ep." + ExpenseParticipants.COL_EXPENSE_ID + " = e." + Expenses.COL_ID
                + " WHERE e." + Expenses.COL_TRIP_ID + " = ? AND ep." + ExpenseParticipants.COL_MEMBER_ID + " = ? AND " + splitCond
                + " ORDER BY e." + Expenses.COL_DATE_TIME + " DESC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId), String.valueOf(memberId)})) {
            while (c.moveToNext()) {
                list.add(mapExpense(c));
            }
        }
        return list;
    }

    public List<Member> getMemberSummariesForTrip(long tripId) {
        List<Member> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT m.*, "
                + "COALESCE((SELECT SUM(e." + Expenses.COL_AMOUNT + ") FROM " + Expenses.TABLE + " e "
                + "WHERE e." + Expenses.COL_TRIP_ID + " = m." + Members.COL_TRIP_ID + " AND e." + Expenses.COL_PAYER_MEMBER_ID + " = m." + Members.COL_ID + "), 0) AS paid_paise, "
                + "COALESCE((SELECT SUM(ep." + ExpenseParticipants.COL_SHARE_AMOUNT + ") FROM " + ExpenseParticipants.TABLE + " ep "
                + "INNER JOIN " + Expenses.TABLE + " e ON ep." + ExpenseParticipants.COL_EXPENSE_ID + " = e." + Expenses.COL_ID + " "
                + "WHERE e." + Expenses.COL_TRIP_ID + " = m." + Members.COL_TRIP_ID + " AND ep." + ExpenseParticipants.COL_MEMBER_ID + " = m." + Members.COL_ID + "), 0) AS share_paise "
                + "FROM " + Members.TABLE + " m "
                + "WHERE m." + Members.COL_TRIP_ID + " = ? "
                + "ORDER BY m." + Members.COL_IS_ORGANIZER + " DESC, m." + Members.COL_ID + " ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                Member m = new Member();
                m.setId(c.getLong(c.getColumnIndexOrThrow(Members.COL_ID)));
                m.setTripId(c.getLong(c.getColumnIndexOrThrow(Members.COL_TRIP_ID)));
                m.setName(c.getString(c.getColumnIndexOrThrow(Members.COL_NAME)));
                m.setColor(c.getString(c.getColumnIndexOrThrow(Members.COL_COLOR)));
                m.setOrganizer(c.getInt(c.getColumnIndexOrThrow(Members.COL_IS_ORGANIZER)) == 1);
                m.setPaidPaise(c.getLong(c.getColumnIndexOrThrow("paid_paise")));
                m.setSharePaise(c.getLong(c.getColumnIndexOrThrow("share_paise")));
                list.add(m);
            }
        }
        return list;
    }

    /**
     * Returns [sharedPaise, personalPaise] for a group trip
     */
    public long[] getSharedVsPersonalTotals(long tripId) {
        long shared = 0L;
        long personal = 0L;
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT "
                + "COALESCE(SUM(CASE WHEN " + Expenses.COL_SPLIT_TYPE + " != 'personal' THEN " + Expenses.COL_AMOUNT + " ELSE 0 END), 0), "
                + "COALESCE(SUM(CASE WHEN " + Expenses.COL_SPLIT_TYPE + " = 'personal' THEN " + Expenses.COL_AMOUNT + " ELSE 0 END), 0) "
                + "FROM " + Expenses.TABLE + " WHERE " + Expenses.COL_TRIP_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            if (c.moveToFirst()) {
                shared = c.getLong(0);
                personal = c.getLong(1);
            }
        }
        return new long[]{shared, personal};
    }

    public List<ParticipantShare> getParticipantShares(long expenseId) {
        List<ParticipantShare> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT ep." + ExpenseParticipants.COL_MEMBER_ID + ", m." + Members.COL_NAME + ", ep." + ExpenseParticipants.COL_SHARE_AMOUNT + " "
                + "FROM " + ExpenseParticipants.TABLE + " ep "
                + "INNER JOIN " + Members.TABLE + " m ON ep." + ExpenseParticipants.COL_MEMBER_ID + " = m." + Members.COL_ID + " "
                + "WHERE ep." + ExpenseParticipants.COL_EXPENSE_ID + " = ? "
                + "ORDER BY m." + Members.COL_ID + " ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(expenseId)})) {
            while (c.moveToNext()) {
                list.add(new ParticipantShare(c.getLong(0), c.getString(1), c.getLong(2)));
            }
        }
        return list;
    }

    public List<Category> getRecentCategories(int limit) {
        List<Category> all = tripDao.getAllCategories();
        List<Category> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + Expenses.COL_CATEGORY_ID + ", MAX(" + Expenses.COL_CREATED_AT + ") AS last_used "
                + "FROM " + Expenses.TABLE
                + " GROUP BY " + Expenses.COL_CATEGORY_ID
                + " ORDER BY last_used DESC LIMIT ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                long catId = c.getLong(0);
                for (Category cat : all) {
                    if (cat.getId() == catId) {
                        result.add(cat);
                        break;
                    }
                }
            }
        }
        for (Category cat : all) {
            if (result.size() >= limit) break;
            boolean exists = false;
            for (Category r : result) {
                if (r.getId() == cat.getId()) {
                    exists = true;
                    break;
                }
            }
            if (!exists) result.add(cat);
        }
        return result;
    }

    public static List<ParticipantShare> buildEqualShares(long totalPaise, List<Long> memberIds) {
        List<ParticipantShare> list = new ArrayList<>();
        if (memberIds == null || memberIds.isEmpty()) return list;
        int n = memberIds.size();
        long base = totalPaise / n;
        long rem = totalPaise % n;
        for (int i = 0; i < n; i++) {
            long share = base + (i < rem ? 1L : 0L);
            list.add(new ParticipantShare(memberIds.get(i), "", share));
        }
        return list;
    }

    private ContentValues buildExpenseValues(Expense exp) {
        ContentValues cv = new ContentValues();
        cv.put(Expenses.COL_TRIP_ID, exp.getTripId());
        cv.put(Expenses.COL_CATEGORY_ID, exp.getCategoryId());
        cv.put(Expenses.COL_AMOUNT, exp.getAmountPaise());
        cv.put(Expenses.COL_DATE_TIME, exp.getDateTime());
        cv.put(Expenses.COL_PLACE, exp.getPlace());
        cv.put(Expenses.COL_NOTES, exp.getNotes());
        cv.put(Expenses.COL_PAYMENT_METHOD, exp.getPaymentMethod());
        if (exp.getPayerMemberId() > 0) {
            cv.put(Expenses.COL_PAYER_MEMBER_ID, exp.getPayerMemberId());
        } else {
            cv.putNull(Expenses.COL_PAYER_MEMBER_ID);
        }
        cv.put(Expenses.COL_SPLIT_TYPE, exp.getSplitType());
        cv.put(Expenses.COL_REVIEW_STATUS, exp.getReviewStatus());
        return cv;
    }

    private void insertShares(SQLiteDatabase db, long expId, List<ParticipantShare> shares) {
        if (shares == null) return;
        for (ParticipantShare ps : shares) {
            ContentValues cv = new ContentValues();
            cv.put(ExpenseParticipants.COL_EXPENSE_ID, expId);
            cv.put(ExpenseParticipants.COL_MEMBER_ID, ps.memberId);
            cv.put(ExpenseParticipants.COL_SHARE_AMOUNT, ps.sharePaise);
            db.insertOrThrow(ExpenseParticipants.TABLE, null, cv);
        }
    }

    private String baseSelectQuery() {
        return "SELECT e.*, "
                + "c." + Categories.COL_NAME + " AS cat_name, "
                + "c." + Categories.COL_ICON + " AS cat_icon, "
                + "c." + Categories.COL_COLOR + " AS cat_color, "
                + "m." + Members.COL_NAME + " AS payer_name, "
                + "t." + Trips.COL_NAME + " AS trip_name, "
                + "(SELECT r." + Receipts.COL_FILE_PATH + " FROM " + Receipts.TABLE + " r WHERE r." + Receipts.COL_EXPENSE_ID + " = e." + Expenses.COL_ID + " LIMIT 1) AS receipt_path, "
                + "(SELECT COUNT(*) FROM " + ExpenseParticipants.TABLE + " ep WHERE ep." + ExpenseParticipants.COL_EXPENSE_ID + " = e." + Expenses.COL_ID + ") AS part_count "
                + "FROM " + Expenses.TABLE + " e "
                + "INNER JOIN " + Categories.TABLE + " c ON e." + Expenses.COL_CATEGORY_ID + " = c." + Categories.COL_ID + " "
                + "INNER JOIN " + Trips.TABLE + " t ON e." + Expenses.COL_TRIP_ID + " = t." + Trips.COL_ID + " "
                + "LEFT JOIN " + Members.TABLE + " m ON e." + Expenses.COL_PAYER_MEMBER_ID + " = m." + Members.COL_ID;
    }

    private Expense mapExpense(Cursor c) {
        Expense e = new Expense();
        e.setId(c.getLong(c.getColumnIndexOrThrow(Expenses.COL_ID)));
        e.setTripId(c.getLong(c.getColumnIndexOrThrow(Expenses.COL_TRIP_ID)));
        e.setCategoryId(c.getLong(c.getColumnIndexOrThrow(Expenses.COL_CATEGORY_ID)));
        e.setAmountPaise(c.getLong(c.getColumnIndexOrThrow(Expenses.COL_AMOUNT)));
        e.setDateTime(c.getLong(c.getColumnIndexOrThrow(Expenses.COL_DATE_TIME)));
        e.setPlace(c.getString(c.getColumnIndexOrThrow(Expenses.COL_PLACE)));
        e.setNotes(c.getString(c.getColumnIndexOrThrow(Expenses.COL_NOTES)));
        e.setPaymentMethod(c.getString(c.getColumnIndexOrThrow(Expenses.COL_PAYMENT_METHOD)));
        int payerIdx = c.getColumnIndexOrThrow(Expenses.COL_PAYER_MEMBER_ID);
        e.setPayerMemberId(c.isNull(payerIdx) ? 0L : c.getLong(payerIdx));
        e.setSplitType(c.getString(c.getColumnIndexOrThrow(Expenses.COL_SPLIT_TYPE)));
        e.setReviewStatus(c.getString(c.getColumnIndexOrThrow(Expenses.COL_REVIEW_STATUS)));
        e.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(Expenses.COL_CREATED_AT)));
        e.setCategoryName(c.getString(c.getColumnIndexOrThrow("cat_name")));
        e.setCategoryIcon(c.getString(c.getColumnIndexOrThrow("cat_icon")));
        e.setCategoryColor(c.getString(c.getColumnIndexOrThrow("cat_color")));
        e.setPayerName(c.getString(c.getColumnIndexOrThrow("payer_name")));
        e.setTripName(c.getString(c.getColumnIndexOrThrow("trip_name")));
        e.setReceiptPath(c.getString(c.getColumnIndexOrThrow("receipt_path")));
        e.setParticipantCount(c.getInt(c.getColumnIndexOrThrow("part_count")));
        return e;
    }
}