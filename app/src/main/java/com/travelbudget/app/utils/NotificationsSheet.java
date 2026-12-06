package com.travelbudget.app.utils;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.DatabaseHelper;
import com.travelbudget.app.data.db.DbContract.Expenses;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.model.Trip;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TravelBudget - Offline Notifications & Alerts Bottom Sheet (Bell Icon)
 * @author Yash Parmar
 */
public final class NotificationsSheet {

    private NotificationsSheet() {
    }

    public static void show(Context context) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        int pad = dp(context, 18);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(context, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(context, 28));

        TextView title = new TextView(context);
        title.setText("Notifications");
        title.setTextSize(20f);
        title.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        List<String[]> alerts = collectAlerts(context);
        if (alerts.isEmpty()) {
            root.addView(buildAlertCard(
                    context,
                    "All caught up!",
                    "No budget warnings or forgotten expense days on active trips.",
                    false
            ));
        } else {
            for (String[] alert : alerts) {
                boolean isWarn = "warn".equals(alert[2]);
                root.addView(buildAlertCard(context, alert[0], alert[1], isWarn));
            }
        }

        dialog.setContentView(root);
        dialog.show();
    }

    private static List<String[]> collectAlerts(Context context) {
        List<String[]> alerts = new ArrayList<>();
        TripDao tripDao = new TripDao(context);
        List<Trip> trips = tripDao.getAllTrips(false);
        long todayEnd = DateUtils.endOfDay(System.currentTimeMillis());

        for (Trip t : trips) {
            if (t.isCompleted()) continue;

            int used = t.getBudgetUsedPercent();
            if (used >= t.getWarnPercent()) {
                String msg = t.getName() + " used " + used + "% of "
                        + MoneyUtils.format(t.getEffectiveTotalBudgetPaise()) + " budget.";
                alerts.add(new String[]{"Budget alert", msg, "warn"});
            }

            // Check forgotten expense days up to today
            int missingDays = countMissingDaysUpToToday(context, t, todayEnd);
            if (missingDays > 0) {
                alerts.add(new String[]{
                        "Forgotten expense?",
                        t.getName() + " has " + missingDays + " day(s) with no expenses logged.",
                        "info"
                });
            }
        }
        return alerts;
    }

    private static int countMissingDaysUpToToday(Context context, Trip trip, long todayEnd) {
        long startDay = DateUtils.startOfDay(trip.getStartDate());
        long checkEnd = Math.min(DateUtils.startOfDay(trip.getEndDate()), DateUtils.startOfDay(todayEnd));
        if (checkEnd < startDay) {
            return 0;
        }

        Set<Long> daysWithExpenses = new HashSet<>();
        SQLiteDatabase db = DatabaseHelper.getInstance(context).getReadableDatabase();
        String sql = "SELECT " + Expenses.COL_DATE_TIME + " FROM " + Expenses.TABLE
                + " WHERE " + Expenses.COL_TRIP_ID + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(trip.getId())})) {
            while (c.moveToNext()) {
                daysWithExpenses.add(DateUtils.startOfDay(c.getLong(0)));
            }
        }

        int totalDaysSoFar = DateUtils.getTripDurationDays(startDay, checkEnd);
        int missing = 0;
        long cursorDay = startDay;
        for (int i = 0; i < totalDaysSoFar; i++) {
            if (!daysWithExpenses.contains(cursorDay)) {
                missing++;
            }
            cursorDay = DateUtils.startOfDay(cursorDay + 25L * 60L * 60L * 1000L);
        }
        return missing;
    }

    private static LinearLayout buildAlertCard(Context ctx, String heading, String body, boolean isWarning) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 12);
        card.setLayoutParams(lp);

        int pad = dp(ctx, 14);
        card.setPadding(pad, pad, pad, pad);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(ctx, 14));
        bg.setColor(ContextCompat.getColor(ctx, isWarning ? R.color.warning_bg : R.color.surface_input));
        bg.setStroke(dp(ctx, 1), ContextCompat.getColor(ctx, isWarning ? R.color.warning_border : R.color.card_border));
        card.setBackground(bg);

        TextView tvHead = new TextView(ctx);
        tvHead.setText(heading);
        tvHead.setTextSize(15f);
        tvHead.setTypeface(null, android.graphics.Typeface.BOLD);
        tvHead.setTextColor(ContextCompat.getColor(ctx, isWarning ? R.color.warning_light : R.color.text_primary));

        TextView tvBody = new TextView(ctx);
        tvBody.setText(body);
        tvBody.setTextSize(13f);
        tvBody.setPadding(0, dp(ctx, 4), 0, 0);
        tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));

        card.addView(tvHead);
        card.addView(tvBody);
        return card;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }
}