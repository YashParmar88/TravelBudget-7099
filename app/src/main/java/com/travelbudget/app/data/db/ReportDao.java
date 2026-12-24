package com.travelbudget.app.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.travelbudget.app.data.db.DbContract.Reports;
import com.travelbudget.app.data.db.DbContract.Trips;
import com.travelbudget.app.model.ReportItem;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.ImageUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - DAO for Generated PDF Reports History
 * @author Yash Parmar
 */
public class ReportDao {

    private final DatabaseHelper dbHelper;

    public ReportDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public long insertReport(long tripId, String fileName, String filePath, long totalAmountPaise) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Reports.COL_TRIP_ID, tripId);
        cv.put(Reports.COL_FILE_NAME, fileName);
        cv.put(Reports.COL_FILE_PATH, filePath);
        cv.put(Reports.COL_TOTAL_AMOUNT, totalAmountPaise);
        cv.put(Reports.COL_CREATED_AT, System.currentTimeMillis());
        return db.insert(Reports.TABLE, null, cv);
    }

    public List<ReportItem> getAllReports() {
        List<ReportItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT r.*, t." + Trips.COL_NAME + " AS trip_name, "
                + "t." + Trips.COL_START_DATE + " AS t_start, t." + Trips.COL_END_DATE + " AS t_end "
                + "FROM " + Reports.TABLE + " r "
                + "INNER JOIN " + Trips.TABLE + " t ON r." + Reports.COL_TRIP_ID + " = t." + Trips.COL_ID + " "
                + "ORDER BY r." + Reports.COL_CREATED_AT + " DESC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                ReportItem item = new ReportItem();
                item.setId(c.getLong(c.getColumnIndexOrThrow(Reports.COL_ID)));
                item.setTripId(c.getLong(c.getColumnIndexOrThrow(Reports.COL_TRIP_ID)));
                item.setFileName(c.getString(c.getColumnIndexOrThrow(Reports.COL_FILE_NAME)));
                item.setFilePath(c.getString(c.getColumnIndexOrThrow(Reports.COL_FILE_PATH)));
                item.setTotalAmountPaise(c.getLong(c.getColumnIndexOrThrow(Reports.COL_TOTAL_AMOUNT)));
                item.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(Reports.COL_CREATED_AT)));
                item.setTripName(c.getString(c.getColumnIndexOrThrow("trip_name")));
                long s = c.getLong(c.getColumnIndexOrThrow("t_start"));
                long e = c.getLong(c.getColumnIndexOrThrow("t_end"));
                item.setDateRangeText(DateUtils.formatDateRange(s, e));
                list.add(item);
            }
        }
        return list;
    }

    public void deleteReport(long reportId, String filePath) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(Reports.TABLE, Reports.COL_ID + " = ?", new String[]{String.valueOf(reportId)});
        ImageUtils.deleteFileQuietly(filePath);
    }
}