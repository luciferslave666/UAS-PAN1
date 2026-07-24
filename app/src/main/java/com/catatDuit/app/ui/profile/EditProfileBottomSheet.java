package com.catatDuit.app.ui.profile;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.catatDuit.app.R;
import com.catatDuit.app.data.repository.AuthRepository;
import com.catatDuit.app.utils.CloudinaryHelper;
import com.catatDuit.app.utils.CustomToast;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

public class EditProfileBottomSheet extends BottomSheetDialogFragment {

    public interface OnProfileUpdatedListener {
        void onProfileUpdated();
    }

    private AuthRepository authRepository;
    private TextInputEditText etDisplayName;
    private ImageView imgEditAvatar;
    private TextView tvEditAvatarInitials;
    private MaterialButton btnChoosePhoto, btnSaveProfile;
    private LinearProgressIndicator progressSaveProfile;

    private String selectedPhotoUriString = "";
    private OnProfileUpdatedListener listener;
    private boolean isUploading = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> photoPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedPhotoUriString = uri.toString();
                    if (isUiAvailable()) {
                        updateAvatarPreview(selectedPhotoUriString,
                                etDisplayName.getText() != null ? etDisplayName.getText().toString() : "");
                    }
                }
            }
    );

    public void setOnProfileUpdatedListener(OnProfileUpdatedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_edit_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());

        etDisplayName = view.findViewById(R.id.et_display_name);
        imgEditAvatar = view.findViewById(R.id.img_edit_avatar);
        tvEditAvatarInitials = view.findViewById(R.id.tv_edit_avatar_initials);
        btnChoosePhoto = view.findViewById(R.id.btn_choose_photo);
        btnSaveProfile = view.findViewById(R.id.btn_save_profile);
        progressSaveProfile = view.findViewById(R.id.progress_save_profile);

        String currentName = authRepository.getDisplayName();
        selectedPhotoUriString = authRepository.getProfilePhotoUri();

        etDisplayName.setText(currentName);
        updateAvatarPreview(selectedPhotoUriString, currentName);

        btnChoosePhoto.setOnClickListener(v -> photoPickerLauncher.launch("image/*"));
        btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void updateAvatarPreview(String photoUriStr, String name) {
        if (photoUriStr != null && !photoUriStr.isEmpty()) {
            try {
                imgEditAvatar.setVisibility(View.VISIBLE);
                tvEditAvatarInitials.setVisibility(View.GONE);
                if (getContext() != null) {
                    Glide.with(getContext())
                            .load(photoUriStr)
                            .placeholder(R.drawable.bg_circle_avatar)
                            .into(imgEditAvatar);
                }
                return;
            } catch (Exception ignored) {}
        }

        imgEditAvatar.setVisibility(View.GONE);
        tvEditAvatarInitials.setVisibility(View.VISIBLE);

        if (name != null && !name.trim().isEmpty()) {
            tvEditAvatarInitials.setText(String.valueOf(name.trim().charAt(0)).toUpperCase());
        } else {
            tvEditAvatarInitials.setText("U");
        }
    }

    // Cegah dismiss saat upload sedang berjalan
    @Override
    public void dismiss() {
        if (isUploading) return;
        super.dismiss();
    }

    @Override
    public void onDestroyView() {
        isUploading = false;
        super.onDestroyView();
    }

    private void saveProfile() {
        String newName = etDisplayName.getText() != null ? etDisplayName.getText().toString().trim() : "";
        if (newName.isEmpty()) {
            CustomToast.showError(getContext(), "Nama tampilan tidak boleh kosong");
            return;
        }

        authRepository.setDisplayName(newName);

        // Simpan Application context sebelum async — mencegah null setelah dismiss
        final Context appContext = requireContext().getApplicationContext();
        final String userId = authRepository.getCurrentUserId();

        if (selectedPhotoUriString != null && (selectedPhotoUriString.startsWith("content://") || selectedPhotoUriString.startsWith("file://"))) {
            setSaving(true, "Mengunggah foto...");

            CloudinaryHelper.uploadProfileImage(appContext, Uri.parse(selectedPhotoUriString), new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String imageUrl) {
                    // Simpan URL Cloudinary (bukan URI lokal)
                    authRepository.setProfilePhotoUri(imageUrl);

                    runOnMainThread(() -> {
                        if (isUiAvailable()) btnSaveProfile.setText("Menyimpan ke cloud...");
                    });
                    com.catatDuit.app.data.sync.CloudSyncManager.pushUserProfile(
                            appContext, userId, authRepository.getDisplayName(), imageUrl,
                            new com.catatDuit.app.data.sync.CloudSyncManager.ProfileSaveCallback() {
                                @Override
                                public void onSuccess() {
                                    runOnMainThread(() -> finishSavingProfile());
                                }

                                @Override
                                public void onError(String error) {
                                    runOnMainThread(() -> showSaveError(error));
                                }
                            });
                }

                @Override
                public void onError(String error) {
                    runOnMainThread(() -> showSaveError("Gagal mengunggah foto: " + error));
                }
            });
        } else {
            // Foto sudah berupa URL Cloudinary atau kosong — langsung simpan
            if (selectedPhotoUriString != null && !selectedPhotoUriString.isEmpty()
                    && !selectedPhotoUriString.startsWith("content://") && !selectedPhotoUriString.startsWith("file://")) {
                authRepository.setProfilePhotoUri(selectedPhotoUriString);
            }

            setSaving(true, "Menyimpan ke cloud...");
            com.catatDuit.app.data.sync.CloudSyncManager.pushUserProfile(
                    appContext, userId, authRepository.getDisplayName(), authRepository.getProfilePhotoUri(),
                    new com.catatDuit.app.data.sync.CloudSyncManager.ProfileSaveCallback() {
                        @Override
                        public void onSuccess() {
                            runOnMainThread(() -> finishSavingProfile());
                        }

                        @Override
                        public void onError(String error) {
                            runOnMainThread(() -> showSaveError(error));
                        }
                    });
        }
    }

    private void setSaving(boolean saving, String buttonText) {
        if (!isUiAvailable()) return;
        isUploading = saving;
        setCancelable(!saving);
        btnSaveProfile.setEnabled(!saving);
        btnChoosePhoto.setEnabled(!saving);
        if (progressSaveProfile != null) progressSaveProfile.setVisibility(saving ? View.VISIBLE : View.GONE);
        if (buttonText != null) btnSaveProfile.setText(buttonText);
    }

    private void showSaveError(String error) {
        if (!isUiAvailable()) return;
        setSaving(false, "Simpan Perubahan");
        if (getContext() != null) CustomToast.showError(getContext(), "Belum tersimpan di cloud: " + error);
    }

    /** Cloudinary may deliver callbacks from a worker thread. Keep all view work on the main thread. */
    private void runOnMainThread(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            mainHandler.post(action);
        }
    }

    private boolean isUiAvailable() {
        return isAdded() && getView() != null && btnSaveProfile != null && btnChoosePhoto != null;
    }

    private void finishSavingProfile() {
        if (!isUiAvailable()) return;
        Context context = getContext();
        if (context != null) CustomToast.showSuccess(context, "Profil berhasil tersimpan di cloud");
        if (listener != null) listener.onProfileUpdated();
        setSaving(false, null);
        EditProfileBottomSheet.super.dismiss();
    }
}
