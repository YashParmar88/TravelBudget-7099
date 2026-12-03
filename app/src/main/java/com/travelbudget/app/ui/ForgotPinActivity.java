package com.travelbudget.app.ui;

import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.databinding.ActivityForgotPinBinding;

/**
 * TravelBudget - Reset PIN using Device Lock / Biometric (100% offline)
 * @author Yash Parmar
 */
public class ForgotPinActivity extends AppCompatActivity {

    private ActivityForgotPinBinding binding;

    private final ActivityResultLauncher<Intent> setPinLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    setResult(RESULT_OK);
                    finish();
                }
            });

    private final ActivityResultLauncher<Intent> deviceCredentialLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    openSetNewPin();
                } else {
                    Toast.makeText(this, "Verification cancelled", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityForgotPinBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootForgotPin, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnBackToPin.setOnClickListener(v -> finish());
        binding.btnVerifyPhoneLock.setOnClickListener(v -> startPhoneLockVerification());
    }

    private void startPhoneLockVerification() {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            new AlertDialog.Builder(this)
                    .setTitle("No phone lock set")
                    .setMessage("This device has no screen lock PIN/pattern. Reset TravelBudget PIN anyway?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Reset PIN", (d, w) -> openSetNewPin())
                    .show();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricPrompt prompt = new BiometricPrompt(
                    this,
                    ContextCompat.getMainExecutor(this),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                            super.onAuthenticationSucceeded(result);
                            openSetNewPin();
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                            super.onAuthenticationError(errorCode, errString);
                            Toast.makeText(ForgotPinActivity.this, errString, Toast.LENGTH_SHORT).show();
                        }
                    });

            BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Verify it is you")
                    .setSubtitle("Use your phone lock or biometric to reset PIN")
                    .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build();

            prompt.authenticate(info);
        } else {
            @SuppressWarnings("deprecation")
            Intent intent = km.createConfirmDeviceCredentialIntent(
                    "Verify it is you",
                    "Use your phone lock to reset TravelBudget PIN");
            if (intent != null) {
                deviceCredentialLauncher.launch(intent);
            } else {
                openSetNewPin();
            }
        }
    }

    private void openSetNewPin() {
        Intent intent = new Intent(this, SetPinActivity.class);
        setPinLauncher.launch(intent);
    }
}