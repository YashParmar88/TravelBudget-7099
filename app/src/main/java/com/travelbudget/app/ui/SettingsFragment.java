package com.travelbudget.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.BuildConfig;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentSettingsBinding;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - Complete Settings Screen (Security, Customise, Data, Support)
 * @author Yash Parmar
 */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private TripDao tripDao;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());

        binding.switchSetAppLock.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            if (checked) {
                startActivity(new Intent(requireContext(), SetPinActivity.class));
            } else {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Turn off App Lock?")
                        .setMessage("Anyone using this phone will be able to open TravelBudget without a PIN.")
                        .setNegativeButton("Cancel", (d, w) -> binding.switchSetAppLock.setChecked(true))
                        .setPositiveButton("Turn off", (d, w) -> {
                            SecurityUtils.disableAppLock(tripDao);
                            refreshState();
                        })
                        .show();
            }
        });

        binding.switchSetBiometric.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            if (checked && !SecurityUtils.isAppLockEnabled(tripDao)) {
                binding.switchSetBiometric.setChecked(false);
                Toast.makeText(requireContext(), "Set a 4-digit PIN first.", Toast.LENGTH_SHORT).show();
                return;
            }
            SecurityUtils.setBiometricEnabled(tripDao, checked);
        });

        binding.rowChangePin.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SetPinActivity.class)));

        binding.rowAutoLockSetting.setOnClickListener(v -> showAutoLockDialog());
        binding.rowSetAppearance.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AppearanceActivity.class)));
        binding.rowSetCategories.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CategoriesActivity.class)));
        binding.rowSetNotifications.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsSettingsActivity.class)));
        binding.rowSetBackup.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Backup & Restore coming on Day 24!", Toast.LENGTH_SHORT).show());
        binding.rowSetExport.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Export CSV/PDF/JSON coming on Day 24!", Toast.LENGTH_SHORT).show());
        binding.rowSetReports.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ReportsActivity.class)));
        binding.rowSetHelp.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), HelpFaqActivity.class)));
        binding.rowSetAbout.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AboutActivity.class)));

        refreshState();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshState();
    }

    private void refreshState() {
        if (binding == null || tripDao == null) return;
        boolean lockOn = SecurityUtils.isAppLockEnabled(tripDao);
        binding.switchSetAppLock.setChecked(lockOn);
        binding.switchSetBiometric.setChecked(lockOn && SecurityUtils.isBiometricEnabled(tripDao));

        int mins = SecurityUtils.getAutoLockMinutes(tripDao);
        binding.tvSetAutoLockVal.setText(mins == 0 ? "Immediately" : (mins == 5 ? "5 minutes" : "1 minute"));

        String theme = tripDao.getSetting("theme_mode", "dark");
        binding.tvSetAppearanceSub.setText(theme.substring(0, 1).toUpperCase() + theme.substring(1));

        int catCount = tripDao.getAllCategories().size();
        binding.tvSetCatSub.setText(catCount + " total");

        String lastBak = tripDao.getSetting("last_backup_label", "");
        binding.tvSetBackupSub.setText(lastBak.isEmpty() ? "Local backup file" : "Last: " + lastBak);
        binding.tvSetAboutSub.setText("v1.0.0 · Built by " + BuildConfig.DEVELOPER_NAME);
    }

    private void showAutoLockDialog() {
        String[] labels = {"Immediately", "1 minute", "5 minutes"};
        int[] values = {0, 1, 5};
        new AlertDialog.Builder(requireContext())
                .setTitle("Auto-lock after")
                .setItems(labels, (d, which) -> {
                    SecurityUtils.setAutoLockMinutes(tripDao, values[which]);
                    refreshState();
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}