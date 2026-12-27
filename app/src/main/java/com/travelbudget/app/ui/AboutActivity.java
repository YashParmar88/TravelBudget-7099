package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.BuildConfig;
import com.travelbudget.app.databinding.ActivityAboutBinding;

/**
 * TravelBudget - About & Privacy Screen
 * @author Yash Parmar
 */
public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        ActivityAboutBinding binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAbout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.tvAboutDeveloper.setText("Developed by " + BuildConfig.DEVELOPER_NAME);
        binding.btnBack.setOnClickListener(v -> finish());

        binding.rowAboutPermissions.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Permissions used")
                .setMessage("• Camera: Take bill photos offline.\n"
                        + "• Biometric: Fingerprint/Face app lock.\n"
                        + "• Notifications: Optional daily expense reminders.")
                .setNegativeButton("Close", null)
                .setPositiveButton("App Settings", (d, w) -> {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", getPackageName(), null));
                    startActivity(i);
                })
                .show());

        binding.rowAboutLicences.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Open-source licences")
                .setMessage("• AndroidX AppCompat, ConstraintLayout & Biometric (Apache 2.0)\n"
                        + "• Material Components for Android (Apache 2.0)\n"
                        + "• MPAndroidChart v3.1.0 by Philipp Jahoda (Apache 2.0)\n\n"
                        + "App Built by " + BuildConfig.DEVELOPER_NAME)
                .setPositiveButton("OK", null)
                .show());
    }
}