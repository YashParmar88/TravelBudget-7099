package com.travelbudget.app.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * TravelBudget - Date, Time & Trip Day Calculation Utility
 * Date format: "14 Nov 2026", Time format: "8:30 PM"
 *
 * @author Yash Parmar
 */
public final class DateUtils {

    private static final long ONE_DAY_MS = 24L * 60L * 60L * 1000L;

    private DateUtils() {
    }

    public static String formatDate(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH);
        return sdf.format(new Date(millis));
    }

    public static String formatShortDate(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM", Locale.ENGLISH);
        return sdf.format(new Date(millis));
    }

    public static String formatTime(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
        return sdf.format(new Date(millis));
    }

    public static String formatDateTime(long millis) {
        return formatShortDate(millis) + " · " + formatTime(millis);
    }

    public static String formatFullDateTime(long millis) {
        return formatDate(millis) + " · " + formatTime(millis);
    }

    /**
     * Formats trip date range cleanly like "12–17 Nov 2026" or "29 Nov – 02 Dec 2026"
     */
    public static String formatDateRange(long startMillis, long endMillis) {
        Calendar c1 = Calendar.getInstance();
        c1.setTimeInMillis(startMillis);
        Calendar c2 = Calendar.getInstance();
        c2.setTimeInMillis(endMillis);

        int y1 = c1.get(Calendar.YEAR);
        int y2 = c2.get(Calendar.YEAR);
        int m1 = c1.get(Calendar.MONTH);
        int m2 = c2.get(Calendar.MONTH);

        if (y1 == y2 && m1 == m2) {
            SimpleDateFormat dayOnly = new SimpleDateFormat("dd", Locale.ENGLISH);
            SimpleDateFormat monthYear = new SimpleDateFormat("MMM yyyy", Locale.ENGLISH);
            return dayOnly.format(new Date(startMillis)) + "–"
                    + dayOnly.format(new Date(endMillis)) + " "
                    + monthYear.format(new Date(endMillis));
        } else if (y1 == y2) {
            return formatShortDate(startMillis) + " – " + formatDate(endMillis);
        } else {
            return formatDate(startMillis) + " – " + formatDate(endMillis);
        }
    }

    /**
     * Inclusive trip days count (e.g. 12 Nov to 17 Nov = 6 days)
     */
    public static int getTripDurationDays(long startMillis, long endMillis) {
        long s = startOfDay(startMillis);
        long e = startOfDay(endMillis);
        if (e < s) {
            return 0;
        }
        long diffDays = (e - s + (ONE_DAY_MS / 2L)) / ONE_DAY_MS;
        return (int) diffDays + 1;
    }

    /**
     * Returns 1-based day number within trip (Day 1, Day 2...)
     */
    public static int getDayNumber(long tripStartMillis, long targetMillis) {
        long s = startOfDay(tripStartMillis);
        long t = startOfDay(targetMillis);
        long diffDays = (t - s + (ONE_DAY_MS / 2L)) / ONE_DAY_MS;
        return (int) diffDays + 1;
    }

    public static long startOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long endOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }

    public static long getStartOfCurrentMonth() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return startOfDay(cal.getTimeInMillis());
    }

    public static long getEndOfCurrentMonth() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        return endOfDay(cal.getTimeInMillis());
    }

    public static String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) {
            return "Good morning";
        } else if (hour < 17) {
            return "Good afternoon";
        } else {
            return "Good evening";
        }
    }
}