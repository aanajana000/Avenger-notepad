package com.cartooninc.avengersnotepad.ui.security;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.cartooninc.avengersnotepad.R;
import com.cartooninc.avengersnotepad.data.SettingsManager;
import com.cartooninc.avengersnotepad.ui.main.MainActivity;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.ThemeHelper;
import com.cartooninc.avengersnotepad.util.ValidationUtil;
import com.google.android.material.button.MaterialButton;

import java.util.concurrent.Executor;

public class LockActivity extends AppCompatActivity {
    public static final String EXTRA_MODE = "extra_mode";
    public static final String MODE_UNLOCK_APP = "unlock_app";
    public static final String MODE_UNLOCK_RETURN = "unlock_return";
    public static final String MODE_VERIFY_NOTE = "verify_note";
    public static final String MODE_SETUP_PIN = "setup_pin";
    public static final String MODE_CHANGE_PIN = "change_pin";

    private SecurityManager security;
    private String mode = MODE_UNLOCK_APP;
    private StringBuilder entered = new StringBuilder();
    private String firstPin = null;
    private boolean oldPinVerified = false;

    private TextView tvTitle, tvSubtitle, tvError;
    private LinearLayout dotsContainer;
    private ImageButton btnBio;
    private MaterialButton btnConfirm, btnForgot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeHelper.applyScreenSecurity(this, new SettingsManager(this));
        setContentView(R.layout.activity_lock);

        security = new SecurityManager(this);
        String m = getIntent().getStringExtra(EXTRA_MODE);
        if (m != null) mode = m;

        tvTitle = findViewById(R.id.tv_lock_title);
        tvSubtitle = findViewById(R.id.tv_lock_subtitle);
        tvError = findViewById(R.id.tv_lock_error);
        dotsContainer = findViewById(R.id.dots_pin);
        btnBio = findViewById(R.id.key_bio);
        btnConfirm = findViewById(R.id.btn_confirm_pin);
        btnForgot = findViewById(R.id.btn_forgot_pin);

        int[] keyIds = {R.id.key_0, R.id.key_1, R.id.key_2, R.id.key_3, R.id.key_4,
                R.id.key_5, R.id.key_6, R.id.key_7, R.id.key_8, R.id.key_9};
        for (int id : keyIds) {
            TextView tv = findViewById(id);
            tv.setOnClickListener(v -> onDigit(tv.getText().toString()));
        }

        findViewById(R.id.key_back).setOnClickListener(v -> {
            if (entered.length() > 0) {
                entered.deleteCharAt(entered.length() - 1);
                tvError.setText("");
                renderDots();
            }
        });

        btnConfirm.setOnClickListener(v -> submitPin());
        btnForgot.setOnClickListener(v -> showRecoveryDialog());
        btnBio.setOnClickListener(v -> launchBiometric());

        configureModeUi();
        renderDots();

        if ((MODE_UNLOCK_APP.equals(mode) || MODE_UNLOCK_RETURN.equals(mode) || MODE_VERIFY_NOTE.equals(mode))
                && security.isBiometricEnabled() && security.canUseBiometric(this)) {
            launchBiometric();
        }
    }

    private void configureModeUi() {
        boolean isSetup = MODE_SETUP_PIN.equals(mode);
        boolean isChange = MODE_CHANGE_PIN.equals(mode);
        btnConfirm.setVisibility(View.VISIBLE);
        if (isSetup) {
            tvTitle.setText(R.string.lock_create_pin);
            tvSubtitle.setText("Enter 4–6 digits, then tap Confirm");
            btnBio.setVisibility(View.INVISIBLE);
            btnForgot.setVisibility(View.GONE);
        } else if (isChange) {
            tvTitle.setText("Enter Current PIN");
            tvSubtitle.setText("Verify your existing PIN before changing");
            btnBio.setVisibility(View.INVISIBLE);
            btnForgot.setVisibility(View.VISIBLE);
        } else {
            tvTitle.setText((MODE_UNLOCK_APP.equals(mode) || MODE_UNLOCK_RETURN.equals(mode)) ? "Unlock Avengers Notepad" : "Unlock Private Note");
            tvSubtitle.setText("Enter your 4–6 digit PIN");
            btnBio.setVisibility(security.isBiometricEnabled() && security.canUseBiometric(this)
                    ? View.VISIBLE : View.INVISIBLE);
            btnForgot.setVisibility(View.VISIBLE);
        }
    }

    private void onDigit(String d) {
        if (entered.length() >= 6) return;
        entered.append(d);
        tvError.setText("");
        renderDots();

        // Auto-submit on exact 4-6 digits if unlocking & matches
        if ((MODE_UNLOCK_APP.equals(mode) || MODE_UNLOCK_RETURN.equals(mode) || MODE_VERIFY_NOTE.equals(mode))
                && entered.length() >= 4 && security.verifyPin(entered.toString())) {
            onUnlockSuccess();
        }
    }

    private void submitPin() {
        String pin = entered.toString();
        if (!ValidationUtil.isValidPin(pin)) {
            tvError.setText("PIN must be 4 to 6 digits.");
            return;
        }
        if (MODE_SETUP_PIN.equals(mode) || (MODE_CHANGE_PIN.equals(mode) && oldPinVerified)) {
            if (firstPin == null) {
                firstPin = pin;
                entered.setLength(0);
                tvTitle.setText(R.string.lock_confirm_pin);
                tvSubtitle.setText("Re-enter the same PIN to confirm");
                renderDots();
            } else if (firstPin.equals(pin)) {
                if (security.setPin(pin)) {
                    Toast.makeText(this, "PIN saved securely (PBKDF2 hashed)", Toast.LENGTH_SHORT).show();
                    if (MODE_SETUP_PIN.equals(mode) && !security.hasRecoveryQA()) {
                        promptSetRecoveryQA();
                    } else {
                        setResult(RESULT_OK);
                        finish();
                    }
                } else {
                    tvError.setText("Failed to save PIN.");
                }
            } else {
                firstPin = null;
                entered.setLength(0);
                tvTitle.setText(R.string.lock_create_pin);
                tvError.setText("PINs did not match. Try again.");
                renderDots();
            }
        } else if (MODE_CHANGE_PIN.equals(mode)) {
            if (security.verifyPin(pin)) {
                oldPinVerified = true;
                entered.setLength(0);
                tvTitle.setText("Enter New PIN");
                tvSubtitle.setText("Choose a new 4–6 digit PIN");
                renderDots();
            } else {
                entered.setLength(0);
                tvError.setText(R.string.lock_wrong_pin);
                renderDots();
            }
        } else {
            if (security.verifyPin(pin)) {
                onUnlockSuccess();
            } else {
                entered.setLength(0);
                tvError.setText(R.string.lock_wrong_pin);
                renderDots();
            }
        }
    }

    private void onUnlockSuccess() {
        SecurityManager.setSessionUnlocked(true);
        if (MODE_UNLOCK_APP.equals(mode)) {
            startActivity(new Intent(this, MainActivity.class));
        } else {
            setResult(RESULT_OK);
        }
        finish();
    }

    private void launchBiometric() {
        if (!security.canUseBiometric(this)) return;
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                onUnlockSuccess();
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                // User cancelled or hardware unavailable — PIN pad remains usable
            }
        });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.lock_biometric_title))
                .setSubtitle(getString(R.string.lock_biometric_subtitle))
                .setNegativeButtonText("Use PIN")
                .build();
        prompt.authenticate(info);
    }

    private void promptSetRecoveryQA() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);
        EditText etQ = new EditText(this);
        etQ.setHint("Recovery question (e.g. First school?)");
        EditText etA = new EditText(this);
        etA.setHint("Your answer (hashed securely)");
        layout.addView(etQ);
        layout.addView(etA);

        new AlertDialog.Builder(this)
                .setTitle("Optional Recovery Question")
                .setMessage("Add a recovery question in case you forget your PIN. Your answer is stored as a salted hash, never plain text.")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    security.setRecoveryQA(etQ.getText().toString(), etA.getText().toString());
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton("Skip", (d, w) -> {
                    setResult(RESULT_OK);
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void showRecoveryDialog() {
        if (!security.hasRecoveryQA()) {
            new AlertDialog.Builder(this)
                    .setTitle("PIN Recovery Policy")
                    .setMessage("No recovery question was configured. For privacy, Avengers Notepad never stores your PIN in plain text or has a hidden backdoor. Only you can unlock protected notes with your PIN or biometrics.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        EditText etAns = new EditText(this);
        etAns.setHint("Your answer");
        new AlertDialog.Builder(this)
                .setTitle("Recovery Question")
                .setMessage(security.getRecoveryQuestion())
                .setView(etAns)
                .setPositiveButton("Verify", (d, w) -> {
                    if (security.verifyRecoveryAnswer(etAns.getText().toString())) {
                        firstPin = null;
                        oldPinVerified = true;
                        mode = MODE_SETUP_PIN;
                        entered.setLength(0);
                        configureModeUi();
                        renderDots();
                        Toast.makeText(this, "Verified! Set a new PIN.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Incorrect recovery answer.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void renderDots() {
        dotsContainer.removeAllViews();
        int total = Math.max(4, entered.length());
        for (int i = 0; i < total; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(22, 22);
            lp.setMargins(10, 0, 10, 0);
            dot.setLayoutParams(lp);
            dot.setBackground(ContextCompat.getDrawable(this,
                    i < entered.length() ? R.drawable.bg_pin_dot_filled : R.drawable.bg_pin_dot_empty));
            dotsContainer.addView(dot);
        }
    }
}
