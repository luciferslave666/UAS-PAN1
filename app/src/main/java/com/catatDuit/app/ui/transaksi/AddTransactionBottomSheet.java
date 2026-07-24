package com.catatDuit.app.ui.transaksi;

import android.Manifest;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Kategori;
import com.catatDuit.app.data.local.entity.Transaksi;
import com.catatDuit.app.data.repository.TransaksiRepository;
import com.catatDuit.app.ui.categories.KategoriViewModel;
import com.catatDuit.app.utils.CustomToast;
import com.catatDuit.app.utils.LocationUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class AddTransactionBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_AMOUNT = "arg_amount";
    private static final String ARG_MERCHANT = "arg_merchant";
    private static final String ARG_CATEGORY = "arg_category";
    private static final String ARG_EDIT_TRANSAKSI = "arg_edit_transaksi";

    private TransaksiViewModel viewModel;
    private KategoriViewModel kategoriViewModel;

    private MaterialButtonToggleGroup toggleType;
    private TextInputEditText etJumlah, etCatatan;
    private AutoCompleteTextView actvKategori;
    private MaterialButton btnSave, btnDetectLocation;
    private TextView tvLocationStatus;
    private LinearProgressIndicator progressSaveTransaction;
    private boolean isSaving = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Double detectedLat = null;
    private Double detectedLng = null;
    private String detectedLocationName = null;
    private Transaksi editingTransaksi = null;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            permissions -> {
                Boolean fineGranted = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseGranted = permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if (Boolean.TRUE.equals(fineGranted) || Boolean.TRUE.equals(coarseGranted)) {
                    fetchLocation();
                } else {
                    CustomToast.showError(getContext(), "Izin lokasi diperlukan untuk mencatat GPS");
                }
            }
    );

    public static AddTransactionBottomSheet newInstance(double amount, String merchant, String category) {
        AddTransactionBottomSheet fragment = new AddTransactionBottomSheet();
        Bundle args = new Bundle();
        args.putDouble(ARG_AMOUNT, amount);
        args.putString(ARG_MERCHANT, merchant);
        args.putString(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }

    public static AddTransactionBottomSheet newInstanceForEdit(Transaksi transaksi) {
        AddTransactionBottomSheet fragment = new AddTransactionBottomSheet();
        Bundle args = new Bundle();
        args.putSerializable(ARG_EDIT_TRANSAKSI, transaksi);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_add_transaction, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TransaksiViewModel.class);
        kategoriViewModel = new ViewModelProvider(requireActivity()).get(KategoriViewModel.class);

        toggleType = view.findViewById(R.id.toggle_type);
        etJumlah = view.findViewById(R.id.et_jumlah);
        etCatatan = view.findViewById(R.id.et_catatan);
        actvKategori = view.findViewById(R.id.actv_kategori);
        btnSave = view.findViewById(R.id.btn_save);
        btnDetectLocation = view.findViewById(R.id.btn_detect_location);
        tvLocationStatus = view.findViewById(R.id.tv_location_status);
        progressSaveTransaction = view.findViewById(R.id.progress_save_transaction);

        if (getArguments() != null && getArguments().containsKey(ARG_EDIT_TRANSAKSI)) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                editingTransaksi = getArguments().getSerializable(ARG_EDIT_TRANSAKSI, Transaksi.class);
            } else {
                editingTransaksi = (Transaksi) getArguments().getSerializable(ARG_EDIT_TRANSAKSI);
            }
        }

        String initialType = "pengeluaran";
        if (editingTransaksi != null && "pemasukan".equalsIgnoreCase(editingTransaksi.getTipe())) {
            initialType = "pemasukan";
            toggleType.check(R.id.btn_type_income);
        } else {
            toggleType.check(R.id.btn_type_expense);
        }

        loadCategoriesForType(initialType);

        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btn_type_income) {
                    loadCategoriesForType("pemasukan");
                } else {
                    loadCategoriesForType("pengeluaran");
                }
            }
        });

        if (editingTransaksi != null) {
            etJumlah.setText(String.valueOf((long) editingTransaksi.getJumlah()));
            etCatatan.setText(editingTransaksi.getCatatan() != null ? editingTransaksi.getCatatan() : "");
            actvKategori.setText(editingTransaksi.getKategori() != null ? editingTransaksi.getKategori() : "", false);
            detectedLat = editingTransaksi.getLatitude();
            detectedLng = editingTransaksi.getLongitude();
            detectedLocationName = editingTransaksi.getNamaLokasi();
            if (detectedLocationName != null && !detectedLocationName.isEmpty()) {
                tvLocationStatus.setText("Lokasi: " + detectedLocationName);
            }
            btnSave.setText("Perbarui Transaksi");
        } else if (getArguments() != null) {
            double initialAmount = getArguments().getDouble(ARG_AMOUNT, 0);
            String initialMerchant = getArguments().getString(ARG_MERCHANT, "");
            String initialCategory = getArguments().getString(ARG_CATEGORY, "");

            if (initialAmount > 0) {
                etJumlah.setText(String.valueOf((long) initialAmount));
            }
            if (initialMerchant != null && !initialMerchant.isEmpty()) {
                etCatatan.setText(initialMerchant);
            }
            if (initialCategory != null && !initialCategory.isEmpty()) {
                actvKategori.setText(initialCategory, false);
            }
        }

        btnDetectLocation.setOnClickListener(v -> requestLocation());

        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void loadCategoriesForType(String tipe) {
        kategoriViewModel.getKategoriByTipe(tipe).observe(getViewLifecycleOwner(), list -> {
            List<String> names = new ArrayList<>();
            if (list != null) {
                for (Kategori k : list) {
                    names.add(k.getNama());
                }
            }
            if (names.isEmpty()) {
                names.add("Lainnya");
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), R.layout.item_dropdown_category, names);
            actvKategori.setAdapter(adapter);

            String currentText = actvKategori.getText() != null ? actvKategori.getText().toString().trim() : "";
            if (currentText.isEmpty() || !names.contains(currentText)) {
                actvKategori.setText(names.get(0), false);
            }
        });
    }

    private void requestLocation() {
        if (LocationUtils.hasLocationPermission(requireContext())) {
            fetchLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchLocation() {
        tvLocationStatus.setText("Mendapatkan lokasi GPS...");
        LocationUtils.getCurrentLocation(requireContext(), new LocationUtils.LocationCallback() {
            @Override
            public void onLocationFetched(double lat, double lng, String locationName) {
                detectedLat = lat;
                detectedLng = lng;
                detectedLocationName = locationName;
                tvLocationStatus.setText("Lokasi: " + locationName);
            }

            @Override
            public void onError(String error) {
                tvLocationStatus.setText("Gagal: " + error);
            }
        });
    }

    private void saveTransaction() {
        String strJumlah = etJumlah.getText() != null ? etJumlah.getText().toString().trim() : "";
        String kategori = actvKategori.getText() != null ? actvKategori.getText().toString().trim() : "Lainnya";
        String catatan = etCatatan.getText() != null ? etCatatan.getText().toString().trim() : "";

        if (strJumlah.isEmpty()) {
            CustomToast.showError(getContext(), "Nominal wajib diisi");
            return;
        }

        double jumlah = parseJumlah(strJumlah);
        if (Double.isNaN(jumlah)) {
            CustomToast.showError(getContext(), "Nominal tidak valid");
            return;
        }

        // ponytail: parser sederhana, upgrade pakai NumberFormat lokal untuk locale-sensitive currency

        if (jumlah <= 0) {
            CustomToast.showError(getContext(), "Nominal harus lebih dari 0");
            return;
        }

        String tipe = toggleType.getCheckedButtonId() == R.id.btn_type_income ? "pemasukan" : "pengeluaran";
        setSaving(true);

        TransaksiRepository.TransactionCallback callback = new TransaksiRepository.TransactionCallback() {
            @Override
            public void onSuccess() {
                runOnMainThread(() -> {
                    if (!isUiAvailable()) return;
                    CustomToast.showSuccess(requireContext(), editingTransaksi != null
                            ? "Transaksi tersimpan di cloud" : "Transaksi berhasil tersimpan di cloud");
                    setSaving(false);
                    dismiss();
                });
            }

            @Override
            public void onError(String error) {
                runOnMainThread(() -> {
                    if (!isUiAvailable()) return;
                    setSaving(false);
                    CustomToast.showError(requireContext(), "Transaksi belum tersimpan di cloud: " + error);
                });
            }
        };

        if (editingTransaksi != null) {
            editingTransaksi.setJumlah(jumlah);
            editingTransaksi.setTipe(tipe);
            editingTransaksi.setKategori(kategori);
            editingTransaksi.setCatatan(catatan);
            editingTransaksi.setLatitude(detectedLat);
            editingTransaksi.setLongitude(detectedLng);
            editingTransaksi.setNamaLokasi(detectedLocationName);


            viewModel.update(editingTransaksi, callback);
        } else {
            viewModel.insert(jumlah, tipe, kategori, catatan, null, detectedLat, detectedLng, detectedLocationName, callback);
        }
    }

    private static double parseJumlah(String str) {
        if (str == null || str.trim().isEmpty()) return Double.NaN;
        // Hapus "Rp", spasi, titik ribuan; support koma desimal
        String cleaned = str.trim()
                .replaceAll("(?i)Rp\\.?\\s*", "")
                .replaceAll("[.\\s]", "")
                .replace(',', '.');
        try {
            double val = Double.parseDouble(cleaned);
            return val > 0 ? val : Double.NaN;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private void setSaving(boolean saving) {
        if (!isUiAvailable()) return;
        isSaving = saving;
        setCancelable(!saving);
        btnSave.setEnabled(!saving);
        btnDetectLocation.setEnabled(!saving);
        if (progressSaveTransaction != null) {
            progressSaveTransaction.setVisibility(saving ? View.VISIBLE : View.GONE);
        }
        btnSave.setText(saving ? "[ MENYIMPAN KE CLOUD... ]" : "[ SIMPAN TRANSAKSI ]");
    }

    @Override
    public void dismiss() {
        if (!isSaving) super.dismiss();
    }

    private void runOnMainThread(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            mainHandler.post(action);
        }
    }

    private boolean isUiAvailable() {
        return isAdded() && getView() != null && btnSave != null && btnDetectLocation != null;
    }
}
