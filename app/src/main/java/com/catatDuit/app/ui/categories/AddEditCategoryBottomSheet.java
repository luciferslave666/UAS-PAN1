package com.catatDuit.app.ui.categories;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Kategori;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

public class AddEditCategoryBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_ID = "arg_id";
    private static final String ARG_NAME = "arg_name";
    private static final String ARG_COLOR = "arg_color";
    private static final String ARG_TYPE = "arg_type";
    private static final String ARG_IS_DEFAULT = "arg_is_default";

    private KategoriViewModel viewModel;
    private TextInputEditText etNamaKategori;
    private GridLayout gridColorPicker;
    private MaterialButtonToggleGroup toggleCategoryType;
    private MaterialButton btnSaveCategory;
    private TextView tvDialogTitle;

    private int selectedColor = Color.parseColor("#F44336");
    private Kategori editingKategori = null;

    private static final int[] PRESET_COLORS = new int[]{
            Color.parseColor("#F44336"), // Merah
            Color.parseColor("#2196F3"), // Biru
            Color.parseColor("#4CAF50"), // Hijau
            Color.parseColor("#E91E63"), // Pink
            Color.parseColor("#FF9800"), // Oranye
            Color.parseColor("#9C27B0"), // Ungu
            Color.parseColor("#00BCD4"), // Cyan
            Color.parseColor("#795548"), // Coklat
            Color.parseColor("#009688"), // Teal
            Color.parseColor("#8BC34A"), // Light Green
            Color.parseColor("#FF5722"), // Deep Orange
            Color.parseColor("#607D8B")  // Blue Grey
    };

    public static AddEditCategoryBottomSheet newInstance(@Nullable Kategori kategori) {
        AddEditCategoryBottomSheet fragment = new AddEditCategoryBottomSheet();
        if (kategori != null) {
            Bundle args = new Bundle();
            args.putString(ARG_ID, kategori.getId());
            args.putString(ARG_NAME, kategori.getNama());
            args.putInt(ARG_COLOR, kategori.getWarna());
            args.putString(ARG_TYPE, kategori.getTipe());
            args.putBoolean(ARG_IS_DEFAULT, kategori.isDefault());
            fragment.setArguments(args);
        }
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottomsheet_add_category, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(KategoriViewModel.class);

        tvDialogTitle = view.findViewById(R.id.tv_dialog_title);
        etNamaKategori = view.findViewById(R.id.et_nama_kategori);
        gridColorPicker = view.findViewById(R.id.grid_color_picker);
        toggleCategoryType = view.findViewById(R.id.toggle_category_type);
        btnSaveCategory = view.findViewById(R.id.btn_save_category);

        if (getArguments() != null && getArguments().containsKey(ARG_NAME)) {
            String id = getArguments().getString(ARG_ID);
            String name = getArguments().getString(ARG_NAME);
            int color = getArguments().getInt(ARG_COLOR);
            String type = getArguments().getString(ARG_TYPE);
            boolean isDefault = getArguments().getBoolean(ARG_IS_DEFAULT);

            editingKategori = new Kategori(name, color, type, isDefault);
            editingKategori.id = id;

            tvDialogTitle.setText("Edit Kategori");
            etNamaKategori.setText(name);
            selectedColor = color;

            if ("pemasukan".equalsIgnoreCase(type)) {
                toggleCategoryType.check(R.id.btn_type_cat_income);
            } else if ("keduanya".equalsIgnoreCase(type)) {
                toggleCategoryType.check(R.id.btn_type_cat_both);
            } else {
                toggleCategoryType.check(R.id.btn_type_cat_expense);
            }
        }

        setupColorPickerGrid();

        btnSaveCategory.setOnClickListener(v -> saveCategory());
    }

    private void setupColorPickerGrid() {
        gridColorPicker.removeAllViews();
        int sizeInPx = (int) (40 * getResources().getDisplayMetrics().density);
        int marginInPx = (int) (6 * getResources().getDisplayMetrics().density);

        for (int i = 0; i < PRESET_COLORS.length; i++) {
            int color = PRESET_COLORS[i];
            MaterialCardView card = new MaterialCardView(requireContext());
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = sizeInPx;
            params.height = sizeInPx;
            params.setMargins(marginInPx, marginInPx, marginInPx, marginInPx);
            card.setLayoutParams(params);

            card.setRadius(sizeInPx / 2f);
            card.setCardBackgroundColor(ColorStateList.valueOf(color));
            card.setCardElevation(0f);

            updateCardStroke(card, color == selectedColor);

            card.setOnClickListener(v -> {
                selectedColor = color;
                updateColorPickerStrokes(); // Refresh strokes without recreating views
            });

            gridColorPicker.addView(card);
        }
    }

    private void updateCardStroke(MaterialCardView card, boolean isSelected) {
        if (isSelected) {
            card.setStrokeColor(Color.BLACK);
            card.setStrokeWidth((int) (3 * getResources().getDisplayMetrics().density));
        } else {
            card.setStrokeWidth(0);
        }
    }

    private void updateColorPickerStrokes() {
        for (int i = 0; i < gridColorPicker.getChildCount(); i++) {
            View child = gridColorPicker.getChildAt(i);
            if (child instanceof MaterialCardView && i < PRESET_COLORS.length) {
                int color = PRESET_COLORS[i];
                updateCardStroke((MaterialCardView) child, color == selectedColor);
            }
        }
    }

    private void saveCategory() {
        String nama = etNamaKategori.getText() != null ? etNamaKategori.getText().toString().trim() : "";
        if (nama.isEmpty()) {
            com.catatDuit.app.utils.CustomToast.showError(getContext(), "Nama kategori tidak boleh kosong");
            return;
        }

        int checkedId = toggleCategoryType.getCheckedButtonId();
        String tipe;
        if (checkedId == R.id.btn_type_cat_income) {
            tipe = "pemasukan";
        } else if (checkedId == R.id.btn_type_cat_both) {
            tipe = "keduanya";
        } else {
            tipe = "pengeluaran";
        }

        if (editingKategori != null) {
            editingKategori.nama = nama;
            editingKategori.warna = selectedColor;
            editingKategori.tipe = tipe;
            viewModel.update(editingKategori);
            com.catatDuit.app.utils.CustomToast.showSuccess(getContext(), "Kategori berhasil diperbarui");
        } else {
            viewModel.insert(nama, selectedColor, tipe);
            com.catatDuit.app.utils.CustomToast.showSuccess(getContext(), "Kategori baru berhasil ditambahkan");
        }

        dismiss();
    }
}
