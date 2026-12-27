package com.travelbudget.app.ui;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityBackupRestoreBinding;
import com.travelbudget.app.utils.BackupManager;
import com.travelbudget.app.utils.DateUtils;

/**
 * TravelBudget - Local Backup & Validated Restore Screen
 * @author Yash Parmar
 */
public class BackupRestoreActivity extends AppCompatActivity {

    private ActivityBackupRestoreBinding binding;
    private TripDao tripDao;
    private String lastCreatedBackupPath = "";

    private final ActivityResultLauncher<String[]> pickBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    handlePickedRestoreFile(uri);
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
        binding = ActivityBackupRestoreBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootBackup, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        binding.switchAutoBackup.setChecked("1".equals(tripDao.getSetting("auto_backup", "0")));
        binding.switchAutoBackup.setOnCheckedChangeListener((b, c) ->
                tripDao.setSetting("auto_backup", c ? "1" : "0"));

        binding.btnBackupNow.setOnClickListener(v -> runBackup());
        binding.btnRestorePicker.setOnClickListener(v -> pickFile());
        binding.btnChooseAnotherFile.setOnClickListener(v -> pickFile());
        binding.btnShareBackup.setOnClickListener(v -> {
            if (!lastCreatedBackupPath.isEmpty()) {
                BackupManager.shareBackupFile(this, lastCreatedBackupPath);
            }
        });

        refreshBackupHeader();
    }

    private void runBackup() {
        binding.cardRestoreError.setVisibility(View.GONE);
        BackupManager.BackupResult res = BackupManager.createBackup(
                this, binding.switchBackupPhotos.isChecked());
        if (res == null) {
            Toast.makeText(this, "Backup failed", Toast.LENGTH_SHORT).show();
            return;
        }
        lastCreatedBackupPath = res.filePath;
        binding.cardBackupSaved.setVisibility(View.VISIBLE);
        binding.tvBackupSavedMsg.setText("Backup saved · " + formatSize(res.sizeBytes));
        refreshBackupHeader();
    }

    private void pickFile() {
        pickBackupLauncher.launch(new String[]{"application/json", "*/*"});
    }

    private void handlePickedRestoreFile(Uri uri) {
        binding.cardBackupSaved.setVisibility(View.GONE);
        BackupManager.ParsedBackup parsed = BackupManager.validateBackupUri(this, uri);
        if (parsed == null) {
            binding.cardRestoreError.setVisibility(View.VISIBLE);
            return;
        }
        binding.cardRestoreError.setVisibility(View.GONE);

        new AlertDialog.Builder(this)
                .setTitle("Restore this backup?")
                .setMessage("Current data will be replaced by backup of "
                        + DateUtils.formatDate(parsed.createdAt)
                        + " (" + parsed.tripCount + " trips, " + parsed.expenseCount + " expenses).")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Restore", (d, w) -> {
                    boolean ok = BackupManager.restoreBackup(this, parsed);
                    if (ok) {
                        Toast.makeText(this, "Backup restored successfully!", Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        binding.cardRestoreError.setVisibility(View.VISIBLE);
                    }
                })
                .show();
    }

    private void refreshBackupHeader() {
        String timeStr = tripDao.getSetting("last_backup_time", "");
        String sizeStr = tripDao.getSetting("last_backup_size", "0");
        lastCreatedBackupPath = tripDao.getSetting("last_backup_path", "");

        if (timeStr.isEmpty()) {
            binding.tvLastBackupDate.setText("Not backed up");
            binding.tvLastBackupMeta.setText("Tap Backup now to save locally");
        } else {
            long ts = Long.parseLong(timeStr);
            long sz = Long.parseLong(sizeStr);
            binding.tvLastBackupDate.setText(DateUtils.formatDate(ts));
            binding.tvLastBackupMeta.setText("Saved on this device · " + formatSize(sz));
        }
    }

    private String formatSize(long bytes) {
        if (bytes >= 1024 * 1024) {
            return String.format(java.util.Locale.ENGLISH, "%.1f MB", bytes / (1024f * 1024f));
        }
        return Math.max(1, bytes / 1024) + " KB";
    }
}