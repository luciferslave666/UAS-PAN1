package com.catatDuit.app.ui.profile;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.catatDuit.app.R;
import com.catatDuit.app.utils.CustomToast;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordBottomSheet extends BottomSheetDialogFragment {

    private TextInputEditText etNewPassword, etConfirmPassword;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_change_password, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etNewPassword = view.findViewById(R.id.et_new_password);
        etConfirmPassword = view.findViewById(R.id.et_confirm_password);

        view.findViewById(R.id.btn_save_password).setOnClickListener(v -> saveNewPassword());
    }

    private void saveNewPassword() {
        String newPass = etNewPassword.getText() != null ? etNewPassword.getText().toString().trim() : "";
        String confirmPass = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(newPass)) {
            etNewPassword.setError("Masukkan kata sandi baru");
            return;
        }

        if (newPass.length() < 6) {
            etNewPassword.setError("Kata sandi minimal 6 karakter");
            return;
        }

        if (!newPass.equals(confirmPass)) {
            etConfirmPassword.setError("Konfirmasi kata sandi tidak cocok");
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            user.updatePassword(newPass)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            CustomToast.showSuccess(getContext(), "Kata sandi akun berhasil diperbarui");
                            dismiss();
                        } else {
                            Exception ex = task.getException();
                            // FIX: Handle FirebaseAuthRecentLoginRequiredException secara eksplisit
                            if (ex instanceof FirebaseAuthRecentLoginRequiredException) {
                                CustomToast.showError(getContext(),
                                        "Sesi login sudah terlalu lama. Harap logout lalu login kembali untuk mengganti kata sandi.");
                            } else {
                                String err = ex != null ? ex.getMessage() : "Gagal memperbarui kata sandi";
                                CustomToast.showError(getContext(), err);
                            }
                        }
                    });
        } else {
            CustomToast.showError(getContext(), "Pengguna tidak terautentikasi");
            dismiss();
        }
    }
}
