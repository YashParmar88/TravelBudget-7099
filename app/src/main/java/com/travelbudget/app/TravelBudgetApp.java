package com.travelbudget.app;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.ui.AppLockActivity;
import com.travelbudget.app.ui.ForgotPinActivity;
import com.travelbudget.app.ui.OnboardingActivity;
import com.travelbudget.app.ui.SetPinActivity;
import com.travelbudget.app.ui.SplashActivity;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - Application Class (App-Wide Auto-Lock, Theme & Text Size)
 * @author Yash Parmar
 */
public class TravelBudgetApp extends Application implements Application.ActivityLifecycleCallbacks {

    private int startedActivities = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        applySavedTheme(new TripDao(this));
        registerActivityLifecycleCallbacks(this);
    }

    public static void applySavedTheme(TripDao tripDao) {
        String mode = tripDao.getSetting("theme_mode", "dark");
        if ("light".equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if ("system".equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        }
    }

    public static float getSavedFontScale(TripDao tripDao) {
        String size = tripDao.getSetting("text_size", "medium");
        if ("small".equals(size)) return 0.88f;
        if ("large".equals(size)) return 1.15f;
        return 1.0f;
    }

    @SuppressWarnings("deprecation")
    public static void applyFontScale(Activity activity, TripDao tripDao) {
        float targetScale = getSavedFontScale(tripDao);
        Configuration config = new Configuration(activity.getResources().getConfiguration());
        if (Math.abs(config.fontScale - targetScale) > 0.02f) {
            config.fontScale = targetScale;
            activity.getResources().updateConfiguration(config, activity.getResources().getDisplayMetrics());
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
        applyFontScale(activity, new TripDao(this));
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        boolean comingFromBackground = (startedActivities == 0);
        startedActivities++;

        if (comingFromBackground && !isAuthScreen(activity)) {
            TripDao tripDao = new TripDao(this);
            if (SecurityUtils.needsUnlock(tripDao)) {
                Intent intent = new Intent(activity, AppLockActivity.class);
                intent.putExtra(AppLockActivity.EXTRA_UNLOCK_ONLY, true);
                activity.startActivity(intent);
            }
        }
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        float targetScale = getSavedFontScale(new TripDao(this));
        float currentScale = activity.getResources().getConfiguration().fontScale;
        if (Math.abs(currentScale - targetScale) > 0.02f) {
            activity.recreate();
        }
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        if (!activity.isChangingConfigurations()) {
            startedActivities = Math.max(0, startedActivities - 1);
            if (startedActivities == 0) {
                SecurityUtils.markBackgrounded();
            }
        }
    }

    private boolean isAuthScreen(Activity a) {
        return a instanceof SplashActivity
                || a instanceof OnboardingActivity
                || a instanceof AppLockActivity
                || a instanceof ForgotPinActivity
                || a instanceof SetPinActivity;
    }

    @Override public void onActivityPaused(@NonNull Activity a) {}
    @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle out) {}
    @Override public void onActivityDestroyed(@NonNull Activity a) {}
}