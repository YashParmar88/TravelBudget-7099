package com.travelbudget.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivitySetPinBinding;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - Set / Change 4-digit PIN (2-step entry + confirm)
 * @author Yash Parmar
 */
public class SetPinActivity extends AppCompatActivity {

    private ActivitySetPinBinding binding;
    private TripDao tripDao;

    private final StringBuilder currentInput = new StringBuilder();
    private String firstPin = "";
    private boolean isConfirmStep = false;
    private int autoLockMinutes = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySetPinBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootSetPin, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        autoLockMinutes = SecurityUtils.getAutoLockMinutes(tripDao);
        binding.switchBiometric.setChecked(SecurityUtils.isBiometricEnabled(tripDao) || !SecurityUtils.isAppLockEnabled(tripDao));
        updateAutoLockLabel();

        binding.btnBack.setOnClickListener(v -> finish());
        binding.rowAutoLock.setOnClickListener(v -> showAutoLockPicker());

        setupKeypad();
        updateUiState();

        binding.btnSavePin.setOnClickListener(v -> attemptSavePin());
    }

    private void setupKeypad() {
        View.OnClickListener digitClick = v -> {
            if (currentInput.length() >= 4) {
                return;
            }
            binding.tvPinError.setVisibility(View.GONE);
            String digit = ((com.google.android.material.button.MaterialButton) v).getText().toString();
            currentInput.append(digit);
            updateDots();

            if (currentInput.length() == 4) {
                onFourDigitsEntered();
            }
        };

        binding.btnKey0.setOnClickListener(digitClick);
        binding.btnKey1.setOnClickListener(digitClick);
        binding.btnKey2.setOnClickListener(digitClick);
        binding.btnKey3.setOnClickListener(digitClick);
        binding.btnKey4.setOnClickListener(digitClick);
        binding.btnKey5.setOnClickListener(digitClick);
        binding.btnKey6.setOnClickListener(digitClick);
        binding.btnKey7.setOnClickListener(digitClick);
        binding.btnKey8.setOnClickListener(digitClick);
        binding.btnKey9.setOnClickListener(digitClick);

        binding.btnKeyBack.setOnClickListener(v -> {
            if (currentInput.length() > 0) {
                currentInput.deleteCharAt(currentInput.length() - 1);
                updateDots();
            }
        });

        binding.btnKeyClear.setOnClickListener(v -> {
            firstPin = "";
            isConfirmStep = false;
            currentInput.setLength(0);
            binding.tvPinError.setVisibility(View.GONE);
            updateUiState();
        });
    }

    private void onFourDigitsEntered() {
        if (!isConfirmStep) {
            firstPin = currentInput.toString();
            currentInput.setLength(0);
            isConfirmStep = true;
            updateUiState();
        } else {
            if (!firstPin.equals(currentInput.toString())) {
                binding.tvPinError.setText("PINs did not match. Enter again.");
                binding.tvPinError.setVisibility(View.VISIBLE);
                currentInput.setLength(0);
                updateDots();
            }
        }
    }

    private void attemptSavePin() {
        if (!isConfirmStep || currentInput.length() != 4) {
            binding.tvPinError.setText("Complete both PIN steps first.");
            binding.tvPinError.setVisibility(View.VISIBLE);
            return;
        }
        if (!firstPin.equals(currentInput.toString())) {
            binding.tvPinError.setText("PINs did not match.");
            binding.tvPinError.setVisibility(View.VISIBLE);
            currentInput.setLength(0);
            updateDots();
            return;
        }

        SecurityUtils.savePin(tripDao, firstPin);
        SecurityUtils.setBiometricEnabled(tripDao, binding.switchBiometric.isChecked());
        SecurityUtils.setAutoLockMinutes(tripDao, autoLockMinutes);

        Toast.makeText(this, "PIN saved securely", Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private void showAutoLockPicker() {
        String[] labels = {"Immediately", "1 minute", "5 minutes"};
        int[] values = {0, 1, 5};
        new AlertDialog.Builder(this)
                .setTitle("Auto-lock after")
                .setItems(labels, (dialog, which) -> {
                    autoLockMinutes = values[which];
                    updateAutoLockLabel();
                })
                .show();
    }

    private void updateAutoLockLabel() {
        if (autoLockMinutes == 0) {
            binding.tvAutoLockValue.setText("Immediately");
        } else if (autoLockMinutes == 5) {
            binding.tvAutoLockValue.setText("5 minutes");
        } else {
            binding.tvAutoLockValue.setText("1 minute");
        }
    }

    private void updateUiState() {
        if (isConfirmStep) {
            binding.tvStepTitle.setText("Confirm your PIN");
            binding.tvStepSubtitle.setText("Step 2 of 2 · Re-enter 4 digits");
            binding.stepDot1.setSelected(true);
            binding.stepDot2.setSelected(true);
        } else {
            binding.tvStepTitle.setText("Create your PIN");
            binding.tvStepSubtitle.setText("Step 1 of 2 · Enter 4 digits");
            binding.stepDot1.setSelected(true);
            binding.stepDot2.setSelected(false);
        }
        updateDots();
    }

    private void updateDots() {
        int len = currentInput.length();
        binding.pinDot1.setSelected(len >= 1);
        binding.pinDot2.setSelected(len >= 2);
        binding.pinDot3.setSelected(len >= 3);
        binding.pinDot4.setSelected(len >= 4);
    }
}