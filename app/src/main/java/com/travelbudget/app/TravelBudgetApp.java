package com.travelbudget.app;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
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
 * TravelBudget - Application Class (App-Wide Auto-Lock & Theme Loader)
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

    @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}
    @Override public void onActivityResumed(@NonNull Activity a) {}
    @Override public void onActivityPaused(@NonNull Activity a) {}
    @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle out) {}
    @Override public void onActivityDestroyed(@NonNull Activity a) {}
}