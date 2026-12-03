package com.travelbudget.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.travelbudget.app.MainActivity;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivitySplashBinding;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - Launch Splash Screen
 * @author Yash Parmar
 */
public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable launchRunnable = this::navigateNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        handler.postDelayed(launchRunnable, 1200L);
    }

    private void navigateNext() {
        TripDao tripDao = new TripDao(this);
        Intent nextIntent;

        if (!SecurityUtils.isOnboardingDone(tripDao)) {
            nextIntent = new Intent(this, OnboardingActivity.class);
        } else if (SecurityUtils.isAppLockEnabled(tripDao)) {
            nextIntent = new Intent(this, AppLockActivity.class);
        } else {
            SecurityUtils.markUnlocked();
            nextIntent = new Intent(this, MainActivity.class);
        }

        startActivity(nextIntent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(launchRunnable);
        super.onDestroy();
    }
}