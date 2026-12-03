package com.travelbudget.app.utils;

import android.os.SystemClock;
import android.util.Base64;

import com.travelbudget.app.data.db.TripDao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * TravelBudget - Offline PIN Hashing (SHA-256 + Salt) & Auto-Lock Manager
 * Never stores plain-text PIN anywhere.
 *
 * @author Yash Parmar
 */
public final class SecurityUtils {

    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_PIN_SALT = "pin_salt";
    private static final String KEY_APP_LOCK = "app_lock_enabled";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_AUTO_LOCK_MIN = "auto_lock_minutes";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";

    private static boolean sessionUnlocked = false;
    private static long lastBackgroundElapsedMs = 0L;

    private SecurityUtils() {
    }

    public static boolean isOnboardingDone(TripDao dao) {
        return "1".equals(dao.getSetting(KEY_ONBOARDING_DONE, "0"));
    }

    public static void setOnboardingDone(TripDao dao) {
        dao.setSetting(KEY_ONBOARDING_DONE, "1");
    }

    public static boolean isAppLockEnabled(TripDao dao) {
        boolean enabled = "1".equals(dao.getSetting(KEY_APP_LOCK, "0"));
        String hash = dao.getSetting(KEY_PIN_HASH, "");
        return enabled && !hash.isEmpty();
    }

    public static boolean isBiometricEnabled(TripDao dao) {
        return "1".equals(dao.getSetting(KEY_BIOMETRIC, "0"));
    }

    public static void setBiometricEnabled(TripDao dao, boolean enabled) {
        dao.setSetting(KEY_BIOMETRIC, enabled ? "1" : "0");
    }

    public static int getAutoLockMinutes(TripDao dao) {
        try {
            return Integer.parseInt(dao.getSetting(KEY_AUTO_LOCK_MIN, "1"));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public static void setAutoLockMinutes(TripDao dao, int minutes) {
        dao.setSetting(KEY_AUTO_LOCK_MIN, String.valueOf(minutes));
    }

    public static void savePin(TripDao dao, String pin) {
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP);
        String hash = sha256(salt + ":" + pin);

        dao.setSetting(KEY_PIN_SALT, salt);
        dao.setSetting(KEY_PIN_HASH, hash);
        dao.setSetting(KEY_APP_LOCK, "1");
        markUnlocked();
    }

    public static boolean verifyPin(TripDao dao, String pin) {
        String salt = dao.getSetting(KEY_PIN_SALT, "");
        String savedHash = dao.getSetting(KEY_PIN_HASH, "");
        if (salt.isEmpty() || savedHash.isEmpty() || pin == null) {
            return false;
        }
        String inputHash = sha256(salt + ":" + pin);
        return MessageDigest.isEqual(
                savedHash.getBytes(StandardCharsets.UTF_8),
                inputHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static void disableAppLock(TripDao dao) {
        dao.setSetting(KEY_APP_LOCK, "0");
        dao.setSetting(KEY_BIOMETRIC, "0");
        dao.setSetting(KEY_PIN_HASH, "");
        dao.setSetting(KEY_PIN_SALT, "");
        sessionUnlocked = true;
    }

    public static void markUnlocked() {
        sessionUnlocked = true;
        lastBackgroundElapsedMs = 0L;
    }

    public static void markBackgrounded() {
        lastBackgroundElapsedMs = SystemClock.elapsedRealtime();
    }

    public static boolean needsUnlock(TripDao dao) {
        if (!isAppLockEnabled(dao)) {
            return false;
        }
        if (!sessionUnlocked) {
            return true;
        }
        if (lastBackgroundElapsedMs == 0L) {
            return false;
        }
        int minutes = getAutoLockMinutes(dao);
        long elapsedMs = SystemClock.elapsedRealtime() - lastBackgroundElapsedMs;
        if (minutes <= 0) {
            return elapsedMs > 1500L; // Immediately
        }
        return elapsedMs >= (minutes * 60_000L);
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 error", e);
        }
    }
}