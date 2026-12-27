package com.travelbudget.app.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityNotificationsSettingsBinding;
import com.travelbudget.app.utils.ReminderReceiver;

/**
 * TravelBudget - Offline Notifications & Daily Reminder Settings
 * @author Yash Parmar
 */
public class NotificationsSettingsActivity extends AppCompatActivity {

    private ActivityNotificationsSettingsBinding binding;
    private TripDao tripDao;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    enableReminder();
                } else {
                    binding.switchDailyReminder.setChecked(false);
                    Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityNotificationsSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootNotifSettings, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        tripDao = new TripDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        binding.switchDailyReminder.setChecked("1".equals(tripDao.getSetting("daily_reminder_enabled", "0")));
        binding.switchBudgetAlerts.setChecked("1".equals(tripDao.getSetting("budget_alert_enabled", "1")));

        binding.switchDailyReminder.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            if (checked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    new AlertDialog.Builder(this)
                            .setTitle("Notification permission")
                            .setMessage("Allow TravelBudget to send offline daily reminders at 8:30 PM.")
                            .setNegativeButton("Not now", (d, w) -> binding.switchDailyReminder.setChecked(false))
                            .setPositiveButton("Allow", (d, w) ->
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS))
                            .show();
                } else {
                    enableReminder();
                }
            } else {
                tripDao.setSetting("daily_reminder_enabled", "0");
                ReminderReceiver.scheduleDailyReminder(this, false);
                Toast.makeText(this, "Daily reminder off", Toast.LENGTH_SHORT).show();
            }
        });

        binding.switchBudgetAlerts.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            tripDao.setSetting("budget_alert_enabled", checked ? "1" : "0");
        });
    }

    private void enableReminder() {
        tripDao.setSetting("daily_reminder_enabled", "1");
        ReminderReceiver.scheduleDailyReminder(this, true);
        Toast.makeText(this, "Daily reminder set for 8:30 PM", Toast.LENGTH_SHORT).show();
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}