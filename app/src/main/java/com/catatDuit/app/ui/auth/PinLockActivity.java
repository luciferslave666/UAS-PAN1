package com.catatDuit.app.ui.auth;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.catatDuit.app.MainActivity;
import com.catatDuit.app.R;
import com.catatDuit.app.data.repository.AuthRepository;
import com.google.android.material.button.MaterialButton;

public class PinLockActivity extends AppCompatActivity {


    private AuthRepository authRepository;
    private final StringBuilder enteredPin = new StringBuilder();
    private View dot1, dot2, dot3, dot4;
    private TextView tvErrorStatus, tvForgotPin;
    private GridLayout gridKeypad;

    private int wrongAttemptsCount = 0;
    private static final int MAX_ATTEMPTS = 3;
    private static final long COOLDOWN_MS = 30000;
    private CountDownTimer cooldownTimer;
    private boolean isLockedOut = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_lock);

        authRepository = new AuthRepository(this);

        // Restore persistent state
        long cooldownUntil = authRepository.getPinCooldownUntil();
        long now = System.currentTimeMillis();
        if (cooldownUntil > now) {
            // Cooldown dari sesi sebelumnya masih aktif
            wrongAttemptsCount = MAX_ATTEMPTS;
            isLockedOut = true;
            long remaining = cooldownUntil - now;
            startCooldownTimer(remaining);
        } else {
            // Cooldown sudah expired — restore counter atau reset
            wrongAttemptsCount = authRepository.getPinWrongAttempts();
            if (wrongAttemptsCount >= MAX_ATTEMPTS) {
                wrongAttemptsCount = 0;
                authRepository.setPinWrongAttempts(0);
            }
        }

        dot1 = findViewById(R.id.dot_1);
        dot2 = findViewById(R.id.dot_2);
        dot3 = findViewById(R.id.dot_3);
        dot4 = findViewById(R.id.dot_4);

        tvErrorStatus = findViewById(R.id.tv_pin_error_status);
        tvForgotPin = findViewById(R.id.tv_forgot_pin);
        gridKeypad = findViewById(R.id.grid_keypad);

        setupKeypad();

        if (tvForgotPin != null) {
            tvForgotPin.setOnClickListener(v -> showForgotPinDialog());
        }
    }

    private void setupKeypad() {
        int[] digitBtnIds = {
                R.id.btn_key_0, R.id.btn_key_1, R.id.btn_key_2, R.id.btn_key_3,
                R.id.btn_key_4, R.id.btn_key_5, R.id.btn_key_6, R.id.btn_key_7,
                R.id.btn_key_8, R.id.btn_key_9
        };

        for (int id : digitBtnIds) {
            MaterialButton btn = findViewById(id);
            if (btn != null) {
                btn.setOnClickListener(v -> {
                    if (isLockedOut) return;
                    if (enteredPin.length() < 4) {
                        enteredPin.append(btn.getText());
                        updateDotsUI();
                        if (enteredPin.length() == 4) {
                            verifyAndAutoSubmit();
                        }
                    }
                });
            }
        }

        MaterialButton btnDelete = findViewById(R.id.btn_key_delete);
        if (btnDelete != null) {
            btnDelete.setOnClickListener(v -> {
                if (isLockedOut) return;
                if (enteredPin.length() > 0) {
                    enteredPin.deleteCharAt(enteredPin.length() - 1);
                    updateDotsUI();
                }
            });
        }

        MaterialButton btnClear = findViewById(R.id.btn_key_clear);
        if (btnClear != null) {
            btnClear.setOnClickListener(v -> {
                if (isLockedOut) return;
                enteredPin.setLength(0);
                updateDotsUI();
            });
        }
    }

    private void updateDotsUI() {
        int length = enteredPin.length();
        int activeColor = ContextCompat.getColor(this, R.color.header_green);
        int inactiveColor = ContextCompat.getColor(this, R.color.pill_inactive);

        dot1.setBackgroundTintList(ColorStateList.valueOf(length >= 1 ? activeColor : inactiveColor));
        dot2.setBackgroundTintList(ColorStateList.valueOf(length >= 2 ? activeColor : inactiveColor));
        dot3.setBackgroundTintList(ColorStateList.valueOf(length >= 3 ? activeColor : inactiveColor));
        dot4.setBackgroundTintList(ColorStateList.valueOf(length >= 4 ? activeColor : inactiveColor));
    }

    private void verifyAndAutoSubmit() {
        String pin = enteredPin.toString();
        if (authRepository.verifyPin(pin)) {
            // PIN Benar
            authRepository.setSessionUnlocked();
            authRepository.resetPinSecurityState();
            com.catatDuit.app.utils.CustomToast.showSuccess(this, "PIN Benar, Membuka Aplikasi...");
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        } else {
            // PIN Salah
            wrongAttemptsCount++;
            authRepository.setPinWrongAttempts(wrongAttemptsCount);
            enteredPin.setLength(0);
            updateDotsUI();

            if (wrongAttemptsCount >= MAX_ATTEMPTS) {
                startCooldownPeriod();
            } else {
                int sisa = MAX_ATTEMPTS - wrongAttemptsCount;
                tvErrorStatus.setVisibility(View.VISIBLE);
                tvErrorStatus.setText("PIN salah! Sisa percobaan: " + sisa);
            }
        }
    }

    private void startCooldownPeriod() {
        isLockedOut = true;
        long until = System.currentTimeMillis() + COOLDOWN_MS;
        authRepository.setPinCooldownUntil(until);
        setKeypadEnabled(false);
        tvErrorStatus.setVisibility(View.VISIBLE);

        startCooldownTimer(COOLDOWN_MS);
    }

    private void startCooldownTimer(long duration) {
        cooldownTimer = new CountDownTimer(duration, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secondsLeft = (int) (millisUntilFinished / 1000);
                tvErrorStatus.setText("3x Salah! Coba lagi dalam " + secondsLeft + " detik");
            }

            @Override
            public void onFinish() {
                isLockedOut = false;
                wrongAttemptsCount = 0;
                authRepository.resetPinSecurityState();
                setKeypadEnabled(true);
                tvErrorStatus.setVisibility(View.INVISIBLE);
                com.catatDuit.app.utils.CustomToast.showInfo(PinLockActivity.this, "Silakan coba masukkan PIN kembali");
            }
        }.start();
    }

    private void setKeypadEnabled(boolean enabled) {
        if (gridKeypad != null) {
            for (int i = 0; i < gridKeypad.getChildCount(); i++) {
                View child = gridKeypad.getChildAt(i);
                child.setEnabled(enabled);
                child.setAlpha(enabled ? 1.0f : 0.4f);
            }
        }
    }

    private void showForgotPinDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Lupa PIN?")
                .setMessage("Jika Anda lupa PIN, Anda dapat keluar akun dan masuk kembali menggunakan email & password Anda untuk mengatur PIN baru.")
                .setPositiveButton("Keluar Akun", (dialog, which) -> {
                    if (cooldownTimer != null) cooldownTimer.cancel();
                    authRepository.logout();
                    authRepository.lockSession();
                    Intent intent = new Intent(this, AuthActivity.class);
                    startActivity(intent);
                    finishAffinity();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cooldownTimer != null) {
            cooldownTimer.cancel();
        }
    }

    @Override
    public void onBackPressed() {
        // Prevent bypassing PIN lock
        finishAffinity();
    }
}
