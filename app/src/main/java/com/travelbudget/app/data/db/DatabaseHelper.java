package com.travelbudget.app.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.travelbudget.app.data.db.DbContract.Categories;
import com.travelbudget.app.data.db.DbContract.ExpenseParticipants;
import com.travelbudget.app.data.db.DbContract.Expenses;
import com.travelbudget.app.data.db.DbContract.Members;
import com.travelbudget.app.data.db.DbContract.Receipts;
import com.travelbudget.app.data.db.DbContract.Reports;
import com.travelbudget.app.data.db.DbContract.Settings;
import com.travelbudget.app.data.db.DbContract.Settlements;
import com.travelbudget.app.data.db.DbContract.Trips;

/**
 * TravelBudget - Core Offline SQLite Database Helper
 * All money values are stored as INTEGER (long) in PAISE (100 paise = ₹1).
 * All dates/timestamps are stored as INTEGER (long) in epoch milliseconds.
 *
 * @author Yash Parmar
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DbContract.DATABASE_NAME, null, DbContract.DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Foreign keys aur ON DELETE CASCADE hamesha ON rakhna zaroori hai
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
        createIndexes(db);
        seedDefaultCategories(db);
        seedDefaultSettings(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future version migrations yahan handle honge (data loss ke bina)
    }

    private void createTables(SQLiteDatabase db) {
        // 1. Trips
        db.execSQL("CREATE TABLE " + Trips.TABLE + " ("
                + Trips.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Trips.COL_NAME + " TEXT NOT NULL, "
                + Trips.COL_DESTINATION + " TEXT NOT NULL, "
                + Trips.COL_TYPE + " TEXT NOT NULL, "
                + Trips.COL_START_DATE + " INTEGER NOT NULL, "
                + Trips.COL_END_DATE + " INTEGER NOT NULL, "
                + Trips.COL_BUDGET_TYPE + " TEXT NOT NULL, "
                + Trips.COL_BUDGET_AMOUNT + " INTEGER NOT NULL, "
                + Trips.COL_WARN_PERCENT + " INTEGER NOT NULL DEFAULT 80, "
                + Trips.COL_WARN_EXCEEDED + " INTEGER NOT NULL DEFAULT 1, "
                + Trips.COL_COVER_COLOR + " TEXT NOT NULL, "
                + Trips.COL_STATUS + " TEXT NOT NULL DEFAULT 'active', "
                + Trips.COL_ARCHIVED + " INTEGER NOT NULL DEFAULT 0, "
                + Trips.COL_CREATED_AT + " INTEGER NOT NULL)");

        // 2. Members
        db.execSQL("CREATE TABLE " + Members.TABLE + " ("
                + Members.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Members.COL_TRIP_ID + " INTEGER NOT NULL, "
                + Members.COL_NAME + " TEXT NOT NULL, "
                + Members.COL_COLOR + " TEXT NOT NULL, "
                + Members.COL_IS_ORGANIZER + " INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY(" + Members.COL_TRIP_ID + ") REFERENCES "
                + Trips.TABLE + "(" + Trips.COL_ID + ") ON DELETE CASCADE, "
                + "UNIQUE(" + Members.COL_TRIP_ID + ", " + Members.COL_NAME + " COLLATE NOCASE))");

        // 3. Categories
        db.execSQL("CREATE TABLE " + Categories.TABLE + " ("
                + Categories.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Categories.COL_NAME + " TEXT NOT NULL, "
                + Categories.COL_ICON + " TEXT NOT NULL, "
                + Categories.COL_COLOR + " TEXT NOT NULL, "
                + Categories.COL_IS_DEFAULT + " INTEGER NOT NULL DEFAULT 0)");

        // 4. Expenses
        db.execSQL("CREATE TABLE " + Expenses.TABLE + " ("
                + Expenses.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Expenses.COL_TRIP_ID + " INTEGER NOT NULL, "
                + Expenses.COL_CATEGORY_ID + " INTEGER NOT NULL, "
                + Expenses.COL_AMOUNT + " INTEGER NOT NULL, "
                + Expenses.COL_DATE_TIME + " INTEGER NOT NULL, "
                + Expenses.COL_PLACE + " TEXT, "
                + Expenses.COL_NOTES + " TEXT, "
                + Expenses.COL_PAYMENT_METHOD + " TEXT NOT NULL, "
                + Expenses.COL_PAYER_MEMBER_ID + " INTEGER, "
                + Expenses.COL_SPLIT_TYPE + " TEXT NOT NULL DEFAULT 'personal', "
                + Expenses.COL_REVIEW_STATUS + " TEXT NOT NULL DEFAULT 'pending', "
                + Expenses.COL_CREATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + Expenses.COL_TRIP_ID + ") REFERENCES "
                + Trips.TABLE + "(" + Trips.COL_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY(" + Expenses.COL_CATEGORY_ID + ") REFERENCES "
                + Categories.TABLE + "(" + Categories.COL_ID + "), "
                + "FOREIGN KEY(" + Expenses.COL_PAYER_MEMBER_ID + ") REFERENCES "
                + Members.TABLE + "(" + Members.COL_ID + "))");

        // 5. Expense Participants
        db.execSQL("CREATE TABLE " + ExpenseParticipants.TABLE + " ("
                + ExpenseParticipants.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + ExpenseParticipants.COL_EXPENSE_ID + " INTEGER NOT NULL, "
                + ExpenseParticipants.COL_MEMBER_ID + " INTEGER NOT NULL, "
                + ExpenseParticipants.COL_SHARE_AMOUNT + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + ExpenseParticipants.COL_EXPENSE_ID + ") REFERENCES "
                + Expenses.TABLE + "(" + Expenses.COL_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY(" + ExpenseParticipants.COL_MEMBER_ID + ") REFERENCES "
                + Members.TABLE + "(" + Members.COL_ID + "))");

        // 6. Settlements
        db.execSQL("CREATE TABLE " + Settlements.TABLE + " ("
                + Settlements.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Settlements.COL_TRIP_ID + " INTEGER NOT NULL, "
                + Settlements.COL_FROM_MEMBER_ID + " INTEGER NOT NULL, "
                + Settlements.COL_TO_MEMBER_ID + " INTEGER NOT NULL, "
                + Settlements.COL_AMOUNT_DUE + " INTEGER NOT NULL, "
                + Settlements.COL_AMOUNT_PAID + " INTEGER NOT NULL DEFAULT 0, "
                + Settlements.COL_STATUS + " TEXT NOT NULL DEFAULT 'pending', "
                + Settlements.COL_METHOD + " TEXT, "
                + Settlements.COL_PAID_DATE + " INTEGER, "
                + "FOREIGN KEY(" + Settlements.COL_TRIP_ID + ") REFERENCES "
                + Trips.TABLE + "(" + Trips.COL_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY(" + Settlements.COL_FROM_MEMBER_ID + ") REFERENCES "
                + Members.TABLE + "(" + Members.COL_ID + "), "
                + "FOREIGN KEY(" + Settlements.COL_TO_MEMBER_ID + ") REFERENCES "
                + Members.TABLE + "(" + Members.COL_ID + "))");

        // 7. Receipts
        db.execSQL("CREATE TABLE " + Receipts.TABLE + " ("
                + Receipts.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Receipts.COL_EXPENSE_ID + " INTEGER NOT NULL, "
                + Receipts.COL_FILE_PATH + " TEXT NOT NULL, "
                + Receipts.COL_CREATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + Receipts.COL_EXPENSE_ID + ") REFERENCES "
                + Expenses.TABLE + "(" + Expenses.COL_ID + ") ON DELETE CASCADE)");

        // 8. Settings
        db.execSQL("CREATE TABLE " + Settings.TABLE + " ("
                + Settings.COL_KEY + " TEXT PRIMARY KEY, "
                + Settings.COL_VALUE + " TEXT)");

        // 9. Reports
        db.execSQL("CREATE TABLE " + Reports.TABLE + " ("
                + Reports.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + Reports.COL_TRIP_ID + " INTEGER NOT NULL, "
                + Reports.COL_FILE_NAME + " TEXT NOT NULL, "
                + Reports.COL_FILE_PATH + " TEXT NOT NULL, "
                + Reports.COL_TOTAL_AMOUNT + " INTEGER NOT NULL, "
                + Reports.COL_CREATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + Reports.COL_TRIP_ID + ") REFERENCES "
                + Trips.TABLE + "(" + Trips.COL_ID + ") ON DELETE CASCADE)");
    }

    private void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX idx_members_trip ON " + Members.TABLE + "(" + Members.COL_TRIP_ID + ")");
        db.execSQL("CREATE INDEX idx_expenses_trip ON " + Expenses.TABLE + "(" + Expenses.COL_TRIP_ID + ")");
        db.execSQL("CREATE INDEX idx_expenses_date ON " + Expenses.TABLE + "(" + Expenses.COL_DATE_TIME + ")");
        db.execSQL("CREATE INDEX idx_expenses_trip_date ON " + Expenses.TABLE + "(" + Expenses.COL_TRIP_ID + ", " + Expenses.COL_DATE_TIME + ")");
        db.execSQL("CREATE INDEX idx_participants_expense ON " + ExpenseParticipants.TABLE + "(" + ExpenseParticipants.COL_EXPENSE_ID + ")");
        db.execSQL("CREATE INDEX idx_settlements_trip ON " + Settlements.TABLE + "(" + Settlements.COL_TRIP_ID + ")");
        db.execSQL("CREATE INDEX idx_receipts_expense ON " + Receipts.TABLE + "(" + Receipts.COL_EXPENSE_ID + ")");
        db.execSQL("CREATE INDEX idx_reports_trip ON " + Reports.TABLE + "(" + Reports.COL_TRIP_ID + ")");
    }

    private void seedDefaultCategories(SQLiteDatabase db) {
        insertDefaultCategory(db, "Petrol & Fuel", "fuel", "#EA580C");
        insertDefaultCategory(db, "Tea & Snacks", "coffee", "#A16207");
        insertDefaultCategory(db, "Breakfast", "coffee", "#D97706");
        insertDefaultCategory(db, "Lunch", "coffee", "#CA8A04");
        insertDefaultCategory(db, "Dinner", "coffee", "#7C3AED");
        insertDefaultCategory(db, "Hotel & Accommodation", "hotel", "#1E3A8A");
        insertDefaultCategory(db, "Activities & Tickets", "ticket", "#0D9488");
        insertDefaultCategory(db, "Transport", "car", "#0D9488");
        insertDefaultCategory(db, "Toll & Parking", "toll", "#475569");
        insertDefaultCategory(db, "Shopping", "bag", "#7C3AED");
        insertDefaultCategory(db, "Other Expenses", "dots", "#475569");
    }

    private void insertDefaultCategory(SQLiteDatabase db, String name, String icon, String color) {
        ContentValues cv = new ContentValues();
        cv.put(Categories.COL_NAME, name);
        cv.put(Categories.COL_ICON, icon);
        cv.put(Categories.COL_COLOR, color);
        cv.put(Categories.COL_IS_DEFAULT, 1);
        db.insert(Categories.TABLE, null, cv);
    }

    private void seedDefaultSettings(SQLiteDatabase db) {
        insertDefaultSetting(db, "theme_mode", "dark");
        insertDefaultSetting(db, "text_size", "medium");
        insertDefaultSetting(db, "app_lock_enabled", "0");
        insertDefaultSetting(db, "biometric_enabled", "0");
        insertDefaultSetting(db, "auto_lock_minutes", "1");
        insertDefaultSetting(db, "last_payment_method", "UPI");
        insertDefaultSetting(db, "daily_reminder_enabled", "0");
        insertDefaultSetting(db, "budget_alert_enabled", "1");
        insertDefaultSetting(db, "developer_name", "Yash Parmar");
    }

    private void insertDefaultSetting(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put(Settings.COL_KEY, key);
        cv.put(Settings.COL_VALUE, value);
        db.insert(Settings.TABLE, null, cv);
    }

    // Quick verification helper
    public int getCategoryCount() {
        SQLiteDatabase db = getReadableDatabase();
        int count = 0;
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + Categories.TABLE, null)) {
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        }
        return count;
    }
}