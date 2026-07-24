package com.catatDuit.app.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.catatDuit.app.R;
import com.catatDuit.app.data.repository.AuthRepository;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

public class PinSetupBottomSheet extends BottomSheetDialogFragment {

    public interface OnPinStatusChangedListener {
        void onPinStatusChanged();
    }

    private AuthRepository authRepository;
    private SwitchMaterial switchEnablePin;
    private LinearLayout layoutPinInputs;
    private TextInputEditText etPinCode, etConfirmPin;
    private MaterialButton btnSavePin;

    private OnPinStatusChangedListener listener;

    public void setOnPinStatusChangedListener(OnPinStatusChangedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_pin_setup, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());

        switchEnablePin = view.findViewById(R.id.switch_enable_pin);
        layoutPinInputs = view.findViewById(R.id.layout_pin_inputs);
        etPinCode = view.findViewById(R.id.et_pin_code);
        etConfirmPin = view.findViewById(R.id.et_confirm_pin);
        btnSavePin = view.findViewById(R.id.btn_save_pin);

        boolean isPinActive = authRepository.isPinEnabled();
        switchEnablePin.setChecked(isPinActive);
        layoutPinInputs.setVisibility(isPinActive ? View.VISIBLE : View.GONE);
        // JANGAN pre-fill kolom dengan hash — biarkan kosong agar user memasukkan PIN baru
        // (lihat audit: PinSetupBottomSheet:60-64)

        switchEnablePin.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutPinInputs.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        btnSavePin.setOnClickListener(v -> savePinSettings());
    }

    private void savePinSettings() {
        boolean enable = switchEnablePin.isChecked();

        if (!enable) {
            authRepository.setPinEnabled(false);
            authRepository.setPinCode("");
            com.catatDuit.app.utils.CustomToast.showInfo(getContext(), "PIN Keamanan dinonaktifkan");
            if (listener != null) listener.onPinStatusChanged();
            dismiss();
            return;
        }

        String pin = etPinCode.getText() != null ? etPinCode.getText().toString().trim() : "";
        String confirmPin = etConfirmPin.getText() != null ? etConfirmPin.getText().toString().trim() : "";

        // Validasi: PIN harus persis 4 digit angka (bukan hanya panjang >= 4)
        if (pin.length() != 4 || !pin.matches("\\d{4}")) {
            com.catatDuit.app.utils.CustomToast.showError(getContext(), "PIN harus 4 digit angka");
            return;
        }

        if (!pin.equals(confirmPin)) {
            com.catatDuit.app.utils.CustomToast.showError(getContext(), "Konfirmasi PIN tidak cocok");
            return;
        }

        authRepository.setPinEnabled(true);
        authRepository.setPinCode(pin);
        com.catatDuit.app.utils.CustomToast.showSuccess(getContext(), "PIN Keamanan berhasil disimpan");

        if (listener != null) listener.onPinStatusChanged();
        dismiss();
    }
}
