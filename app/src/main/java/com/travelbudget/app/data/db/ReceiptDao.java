package com.travelbudget.app.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.travelbudget.app.data.db.DbContract.Categories;
import com.travelbudget.app.data.db.DbContract.Expenses;
import com.travelbudget.app.data.db.DbContract.Receipts;
import com.travelbudget.app.model.ReceiptItem;
import com.travelbudget.app.utils.ImageUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - DAO for Expense Bills & Receipts
 * @author Yash Parmar
 */
public class ReceiptDao {

    private final DatabaseHelper dbHelper;

    public ReceiptDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public void attachReceipt(long expenseId, String filePath) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String oldPath = getReceiptPathForExpense(expenseId);
        if (oldPath != null && !oldPath.equals(filePath)) {
            ImageUtils.deleteFileQuietly(oldPath);
        }

        db.beginTransaction();
        try {
            db.delete(Receipts.TABLE, Receipts.COL_EXPENSE_ID + " = ?",
                    new String[]{String.valueOf(expenseId)});
            ContentValues cv = new ContentValues();
            cv.put(Receipts.COL_EXPENSE_ID, expenseId);
            cv.put(Receipts.COL_FILE_PATH, filePath);
            cv.put(Receipts.COL_CREATED_AT, System.currentTimeMillis());
            db.insertOrThrow(Receipts.TABLE, null, cv);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void removeReceipt(long expenseId) {
        String oldPath = getReceiptPathForExpense(expenseId);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(Receipts.TABLE, Receipts.COL_EXPENSE_ID + " = ?",
                new String[]{String.valueOf(expenseId)});
        if (oldPath != null) {
            ImageUtils.deleteFileQuietly(oldPath);
        }
    }

    public String getReceiptPathForExpense(long expenseId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + Receipts.COL_FILE_PATH + " FROM " + Receipts.TABLE
                + " WHERE " + Receipts.COL_EXPENSE_ID + " = ? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(expenseId)})) {
            if (c.moveToFirst()) return c.getString(0);
        }
        return null;
    }

    public List<ReceiptItem> getReceiptsForTrip(long tripId) {
        List<ReceiptItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT r." + Receipts.COL_ID + ", r." + Receipts.COL_EXPENSE_ID + ", r." + Receipts.COL_FILE_PATH + ", "
                + "e." + Expenses.COL_TRIP_ID + ", e." + Expenses.COL_AMOUNT + ", e." + Expenses.COL_DATE_TIME + ", "
                + "e." + Expenses.COL_PLACE + ", e." + Expenses.COL_NOTES + ", "
                + "c." + Categories.COL_NAME + " AS cat_name "
                + "FROM " + Receipts.TABLE + " r "
                + "INNER JOIN " + Expenses.TABLE + " e ON r." + Receipts.COL_EXPENSE_ID + " = e." + Expenses.COL_ID + " "
                + "INNER JOIN " + Categories.TABLE + " c ON e." + Expenses.COL_CATEGORY_ID + " = c." + Categories.COL_ID + " "
                + "WHERE e." + Expenses.COL_TRIP_ID + " = ? "
                + "ORDER BY e." + Expenses.COL_DATE_TIME + " DESC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                ReceiptItem item = new ReceiptItem();
                item.setId(c.getLong(0));
                item.setExpenseId(c.getLong(1));
                item.setFilePath(c.getString(2));
                item.setTripId(c.getLong(3));
                item.setAmountPaise(c.getLong(4));
                item.setDateTime(c.getLong(5));
                item.setPlace(c.getString(6));
                item.setNotes(c.getString(7));
                item.setCategoryName(c.getString(8));
                list.add(item);
            }
        }
        return list;
    }
}