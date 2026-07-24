package com.catatDuit.app.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;


import com.catatDuit.app.R;
import com.catatDuit.app.data.repository.AuthRepository;

import com.catatDuit.app.ui.auth.AuthActivity;
import com.catatDuit.app.ui.auth.PinLockActivity;
import com.google.android.material.card.MaterialCardView;

public class ProfileSettingsFragment extends Fragment {

    private AuthRepository authRepository;
    private TextView tvEmail, tvName, tvAvatarInitials, tvPinStatus;
    private ImageView imgProfileAvatar;
    private MaterialCardView cardAvatar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());

        tvEmail = view.findViewById(R.id.tv_profile_email);
        tvName = view.findViewById(R.id.tv_profile_name);
        tvAvatarInitials = view.findViewById(R.id.tv_avatar_initials);
        imgProfileAvatar = view.findViewById(R.id.img_profile_avatar);
        cardAvatar = view.findViewById(R.id.card_avatar);

        tvPinStatus = view.findViewById(R.id.tv_pin_status);

        loadProfileData();

        // Click avatar or name to open Edit Profile
        View.OnClickListener editProfileListener = v -> {
            EditProfileBottomSheet bottomSheet = new EditProfileBottomSheet();
            bottomSheet.setOnProfileUpdatedListener(this::loadProfileData);
            bottomSheet.show(getParentFragmentManager(), "EditProfileBottomSheet");
        };

        if (cardAvatar != null) cardAvatar.setOnClickListener(editProfileListener);
        if (tvName != null) tvName.setOnClickListener(editProfileListener);

        View btnEditProfile = view.findViewById(R.id.btn_edit_profile_capsule);
        if (btnEditProfile != null) btnEditProfile.setOnClickListener(editProfileListener);

        // Change Password menu item
        LinearLayout itemChangePassword = view.findViewById(R.id.item_change_password);
        if (itemChangePassword != null) {
            itemChangePassword.setOnClickListener(v -> {
                ChangePasswordBottomSheet changePassSheet = new ChangePasswordBottomSheet();
                changePassSheet.show(getParentFragmentManager(), "ChangePasswordBottomSheet");
            });
        }

        // Notification & Budget menu item
        LinearLayout itemNotifBudget = view.findViewById(R.id.item_notification_budget);
        if (itemNotifBudget != null) {
            itemNotifBudget.setOnClickListener(v -> {
                NotificationBudgetBottomSheet notifSheet = new NotificationBudgetBottomSheet();
                notifSheet.setOnSettingsSavedListener(this::updateBudgetStatusText);
                notifSheet.show(getParentFragmentManager(), "NotificationBudgetBottomSheet");
            });
        }

        // PIN security menu item
        LinearLayout itemPin = view.findViewById(R.id.item_pin_security);
        if (itemPin != null) {
            itemPin.setOnClickListener(v -> {
                PinSetupBottomSheet pinSheet = new PinSetupBottomSheet();
                pinSheet.setOnPinStatusChangedListener(this::updatePinStatusText);
                pinSheet.show(getParentFragmentManager(), "PinSetupBottomSheet");
            });
        }

        // Currency menu item
        LinearLayout itemCurrency = view.findViewById(R.id.item_currency);
        if (itemCurrency != null) {
            itemCurrency.setOnClickListener(v -> com.catatDuit.app.utils.CustomToast.showInfo(getContext(), "Mata Uang saat ini: IDR (Rp)"));
        }

        // Logout button
        view.findViewById(R.id.btn_profile_logout).setOnClickListener(v -> {
            authRepository.logout();
            authRepository.lockSession();
            com.catatDuit.app.utils.CustomToast.showSuccess(getContext(), "Berhasil keluar");
            Intent intent = new Intent(requireActivity(), AuthActivity.class);
            startActivity(intent);
            requireActivity().finish();
        });
    }

    private void loadProfileData() {
        String email = authRepository.getCurrentUserEmail();
        tvEmail.setText(email != null && !email.isEmpty() ? email : "user@example.com");

        String name = authRepository.getDisplayName();
        tvName.setText(name);

        String photoUriStr = authRepository.getProfilePhotoUri();
        com.catatDuit.app.utils.AvatarUtils.bindAvatar(getContext(), name, photoUriStr, imgProfileAvatar, tvAvatarInitials);

        updatePinStatusText();
        updateBudgetStatusText();
    }

    private void updatePinStatusText() {
        if (tvPinStatus != null) {
            if (authRepository.isPinEnabled()) {
                tvPinStatus.setText("Aktif • Kunci PIN diaktifkan");
            } else {
                tvPinStatus.setText("Tidak Aktif • Ketuk untuk mengatur PIN");
            }
        }
    }

    private void updateBudgetStatusText() {
        if (getView() == null) return;
        TextView tvBudgetStatus = getView().findViewById(R.id.tv_budget_status);
        if (tvBudgetStatus != null) {
            com.catatDuit.app.data.local.session.SessionManager session = new com.catatDuit.app.data.local.session.SessionManager(requireContext());
            double budget = session.getMonthlyBudget();
            boolean reminderOn = session.isDailyReminderEnabled();
            String formattedBudget = com.catatDuit.app.utils.CurrencyUtils.formatRupiah(budget);
            tvBudgetStatus.setText("Limit: " + formattedBudget + (reminderOn ? " • Pengingat Aktif" : " • Off"));
        }
    }
}
