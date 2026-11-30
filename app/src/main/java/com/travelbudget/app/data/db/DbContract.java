package com.travelbudget.app.data.db;

/**
 * TravelBudget - SQLite Table & Column Name Constants
 * @author Yash Parmar
 */
public final class DbContract {

    public static final String DATABASE_NAME = "travel_budget.db";
    public static final int DATABASE_VERSION = 1;

    private DbContract() {
        // Prevent instantiation
    }

    // 1. TRIPS TABLE
    public static final class Trips {
        public static final String TABLE = "trips";
        public static final String COL_ID = "id";
        public static final String COL_NAME = "name";
        public static final String COL_DESTINATION = "destination";
        public static final String COL_TYPE = "type";                 // personal | group
        public static final String COL_START_DATE = "start_date";     // epoch millis
        public static final String COL_END_DATE = "end_date";         // epoch millis
        public static final String COL_BUDGET_TYPE = "budget_type";   // total | per_person
        public static final String COL_BUDGET_AMOUNT = "budget_amount"; // paise (long)
        public static final String COL_WARN_PERCENT = "warn_percent"; // 70 | 80 | 90
        public static final String COL_WARN_EXCEEDED = "warn_exceeded"; // 0 | 1
        public static final String COL_COVER_COLOR = "cover_color";   // hex color
        public static final String COL_STATUS = "status";             // active | completed
        public static final String COL_ARCHIVED = "archived";         // 0 | 1
        public static final String COL_CREATED_AT = "created_at";     // epoch millis
    }

    // 2. MEMBERS TABLE
    public static final class Members {
        public static final String TABLE = "members";
        public static final String COL_ID = "id";
        public static final String COL_TRIP_ID = "trip_id";
        public static final String COL_NAME = "name";
        public static final String COL_COLOR = "color";
        public static final String COL_IS_ORGANIZER = "is_organizer"; // 0 | 1
    }

    // 3. CATEGORIES TABLE
    public static final class Categories {
        public static final String TABLE = "categories";
        public static final String COL_ID = "id";
        public static final String COL_NAME = "name";
        public static final String COL_ICON = "icon";
        public static final String COL_COLOR = "color";
        public static final String COL_IS_DEFAULT = "is_default";     // 0 | 1
    }

    // 4. EXPENSES TABLE
    public static final class Expenses {
        public static final String TABLE = "expenses";
        public static final String COL_ID = "id";
        public static final String COL_TRIP_ID = "trip_id";
        public static final String COL_CATEGORY_ID = "category_id";
        public static final String COL_AMOUNT = "amount";             // paise (long)
        public static final String COL_DATE_TIME = "date_time";       // epoch millis
        public static final String COL_PLACE = "place";
        public static final String COL_NOTES = "notes";
        public static final String COL_PAYMENT_METHOD = "payment_method"; // Cash | UPI | Card
        public static final String COL_PAYER_MEMBER_ID = "payer_member_id";
        public static final String COL_SPLIT_TYPE = "split_type";     // equal | custom | personal
        public static final String COL_REVIEW_STATUS = "review_status"; // pending | reviewed | flagged
        public static final String COL_CREATED_AT = "created_at";     // epoch millis
    }

    // 5. EXPENSE PARTICIPANTS TABLE
    public static final class ExpenseParticipants {
        public static final String TABLE = "expense_participants";
        public static final String COL_ID = "id";
        public static final String COL_EXPENSE_ID = "expense_id";
        public static final String COL_MEMBER_ID = "member_id";
        public static final String COL_SHARE_AMOUNT = "share_amount"; // paise (long)
    }

    // 6. SETTLEMENTS TABLE
    public static final class Settlements {
        public static final String TABLE = "settlements";
        public static final String COL_ID = "id";
        public static final String COL_TRIP_ID = "trip_id";
        public static final String COL_FROM_MEMBER_ID = "from_member_id";
        public static final String COL_TO_MEMBER_ID = "to_member_id";
        public static final String COL_AMOUNT_DUE = "amount_due";     // paise (long)
        public static final String COL_AMOUNT_PAID = "amount_paid";   // paise (long)
        public static final String COL_STATUS = "status";             // pending | settled
        public static final String COL_METHOD = "method";             // UPI | Cash | Card
        public static final String COL_PAID_DATE = "paid_date";       // epoch millis
    }

    // 7. RECEIPTS TABLE
    public static final class Receipts {
        public static final String TABLE = "receipts";
        public static final String COL_ID = "id";
        public static final String COL_EXPENSE_ID = "expense_id";
        public static final String COL_FILE_PATH = "file_path";
        public static final String COL_CREATED_AT = "created_at";
    }

    // 8. SETTINGS TABLE
    public static final class Settings {
        public static final String TABLE = "settings";
        public static final String COL_KEY = "setting_key";
        public static final String COL_VALUE = "setting_value";
    }

    // 9. REPORTS TABLE (Saved PDF Closing Reports)
    public static final class Reports {
        public static final String TABLE = "reports";
        public static final String COL_ID = "id";
        public static final String COL_TRIP_ID = "trip_id";
        public static final String COL_FILE_NAME = "file_name";
        public static final String COL_FILE_PATH = "file_path";
        public static final String COL_TOTAL_AMOUNT = "total_amount"; // paise (long)
        public static final String COL_CREATED_AT = "created_at";
    }
}