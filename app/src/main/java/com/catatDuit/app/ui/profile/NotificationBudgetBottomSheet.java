package com.catatDuit.app.ui.profile;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.session.SessionManager;
import com.catatDuit.app.utils.CustomToast;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

public class NotificationBudgetBottomSheet extends BottomSheetDialogFragment {

    private SessionManager sessionManager;
    private TextInputEditText etMonthlyBudget;
    private SwitchMaterial switchDailyReminder, switchBudgetAlert;
    private MaterialButton btnPickTime;
    private View layoutTimePicker;
    private int selectedHour, selectedMinute;
    private Runnable onSettingsSavedListener;

    public void setOnSettingsSavedListener(Runnable listener) {
        this.onSettingsSavedListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_notification_budget, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = new SessionManager(requireContext());

        etMonthlyBudget = view.findViewById(R.id.et_monthly_budget);
        switchDailyReminder = view.findViewById(R.id.switch_daily_reminder);
        switchBudgetAlert = view.findViewById(R.id.switch_budget_alert);
        btnPickTime = view.findViewById(R.id.btn_pick_time);
        layoutTimePicker = view.findViewById(R.id.layout_time_picker);

        // Load existing settings
        double currentBudget = sessionManager.getMonthlyBudget();
        etMonthlyBudget.setText(String.format(Locale.US, "%.0f", currentBudget));

        boolean reminderEnabled = sessionManager.isDailyReminderEnabled();
        switchDailyReminder.setChecked(reminderEnabled);
        layoutTimePicker.setVisibility(reminderEnabled ? View.VISIBLE : View.GONE);

        switchDailyReminder.setOnCheckedChangeListener((btn, isChecked) -> {
            layoutTimePicker.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        switchBudgetAlert.setChecked(sessionManager.isBudgetAlertEnabled());

        selectedHour = sessionManager.getReminderHour();
        selectedMinute = sessionManager.getReminderMinute();
        updateTimeButtonText();

        btnPickTime.setOnClickListener(v -> {
            TimePickerDialog timePicker = new TimePickerDialog(
                    requireContext(),
                    (tView, hourOfDay, minute) -> {
                        selectedHour = hourOfDay;
                        selectedMinute = minute;
                        updateTimeButtonText();
                    },
                    selectedHour,
                    selectedMinute,
                    true
            );
            timePicker.setOnShowListener(dialog -> {
                timePicker.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
                        .setTextColor(ContextCompat.getColor(requireContext(), R.color.nothing_white));
                timePicker.getButton(android.content.DialogInterface.BUTTON_NEGATIVE)
                        .setTextColor(ContextCompat.getColor(requireContext(), R.color.nothing_white));
            });
            timePicker.show();
        });

        view.findViewById(R.id.btn_save_notif_budget).setOnClickListener(v -> saveSettings());
    }

    private void updateTimeButtonText() {
        btnPickTime.setText(String.format(Locale.getDefault(), "%02d:%02d WIB", selectedHour, selectedMinute));
    }

    private void saveSettings() {
        String budgetStr = etMonthlyBudget.getText() != null ? etMonthlyBudget.getText().toString().trim() : "";
        double budget = 5000000.0;
        try {
            if (!budgetStr.isEmpty()) {
                budget = Double.parseDouble(budgetStr);
            }
        } catch (NumberFormatException e) {
            CustomToast.showError(getContext(), "Format nominal budget tidak valid");
            return;
        }

        sessionManager.setMonthlyBudget(budget);
        boolean isReminderEnabled = switchDailyReminder.isChecked();
        sessionManager.setDailyReminderEnabled(isReminderEnabled);
        sessionManager.setReminderTime(selectedHour, selectedMinute);
        sessionManager.setBudgetAlertEnabled(switchBudgetAlert.isChecked());

        // Check POST_NOTIFICATIONS permission on Android 13+
        if (isReminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // Reschedule alarms
        com.catatDuit.app.utils.NotificationScheduler.scheduleDailyReminder(requireContext());

        CustomToast.showSuccess(getContext(), "Pengaturan notifikasi & budget disimpan");
        if (onSettingsSavedListener != null) {
            onSettingsSavedListener.run();
        }
        dismiss();
    }
}
