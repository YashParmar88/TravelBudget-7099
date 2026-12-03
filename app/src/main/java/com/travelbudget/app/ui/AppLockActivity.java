package com.travelbudget.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.MainActivity;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityAppLockBinding;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - PIN & Biometric App Lock Screen
 * @author Yash Parmar
 */
public class AppLockActivity extends AppCompatActivity {

    public static final String EXTRA_UNLOCK_ONLY = "extra_unlock_only";

    private ActivityAppLockBinding binding;
    private TripDao tripDao;
    private final StringBuilder enteredPin = new StringBuilder();
    private boolean unlockOnly = false;

    private final ActivityResultLauncher<Intent> forgotPinLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    onUnlockSuccess();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAppLockBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAppLock, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        unlockOnly = getIntent().getBooleanExtra(EXTRA_UNLOCK_ONLY, false);
        tripDao = new TripDao(this);

        // Back dabane se lock bypass na ho — app minimize ho jaye
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });

        setupKeypad();

        binding.btnForgotPin.setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPinActivity.class);
            forgotPinLauncher.launch(intent);
        });

        if (canUseBiometric()) {
            binding.btnKeyBiometric.setText("Bio");
            binding.btnKeyBiometric.setTextSize(14f);
            showBiometricPrompt();
        }
    }

    private void setupKeypad() {
        View.OnClickListener digitClick = v -> {
            if (enteredPin.length() >= 4) {
                return;
            }
            binding.tvPinError.setVisibility(View.INVISIBLE);
            String digit = ((com.google.android.material.button.MaterialButton) v).getText().toString();
            enteredPin.append(digit);
            updateDots();

            if (enteredPin.length() == 4) {
                verifyEnteredPin();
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
            if (enteredPin.length() > 0) {
                enteredPin.deleteCharAt(enteredPin.length() - 1);
                updateDots();
            }
        });

        binding.btnKeyBiometric.setOnClickListener(v -> {
            if (canUseBiometric()) {
                showBiometricPrompt();
            } else if (enteredPin.length() == 4) {
                verifyEnteredPin();
            }
        });
    }

    private void verifyEnteredPin() {
        if (SecurityUtils.verifyPin(tripDao, enteredPin.toString())) {
            onUnlockSuccess();
        } else {
            enteredPin.setLength(0);
            updateDots();
            binding.tvPinError.setText("Wrong PIN. Try again.");
            binding.tvPinError.setVisibility(View.VISIBLE);
        }
    }

    private boolean canUseBiometric() {
        if (!SecurityUtils.isBiometricEnabled(tripDao)) {
            return false;
        }
        BiometricManager bm = BiometricManager.from(this);
        int res = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK);
        return res == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void showBiometricPrompt() {
        BiometricPrompt prompt = new BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        onUnlockSuccess();
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock TravelBudget")
                .setSubtitle("Touch the fingerprint sensor or look at the camera")
                .setNegativeButtonText("Use PIN")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build();

        prompt.authenticate(info);
    }

    private void onUnlockSuccess() {
        SecurityUtils.markUnlocked();
        if (!unlockOnly) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }
        finish();
    }

    private void updateDots() {
        int len = enteredPin.length();
        binding.pinDot1.setSelected(len >= 1);
        binding.pinDot2.setSelected(len >= 2);
        binding.pinDot3.setSelected(len >= 3);
        binding.pinDot4.setSelected(len >= 4);
    }
}