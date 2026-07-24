package com.catatDuit.app.ui.categories;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Kategori;
import com.catatDuit.app.data.model.KategoriSummary;
import com.catatDuit.app.ui.transaksi.TransaksiViewModel;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.List;

public class CategoriesFragment extends Fragment {

    private TransaksiViewModel transaksiViewModel;
    private KategoriViewModel kategoriViewModel;

    private MaterialButtonToggleGroup toggleMainMode;
    private MaterialButtonToggleGroup toggleCatType;

    private LinearLayout layoutSummaryMode;
    private FrameLayout layoutManageMode;

    private TextView tvCatEmpty;
    private RecyclerView rvCategories;
    private CategoryAdapter summaryAdapter;

    private RecyclerView rvManageCategories;
    private ManageCategoryAdapter manageAdapter;
    private ExtendedFloatingActionButton fabAddCategory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_categories, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        transaksiViewModel = new ViewModelProvider(requireActivity()).get(TransaksiViewModel.class);
        kategoriViewModel = new ViewModelProvider(requireActivity()).get(KategoriViewModel.class);

        toggleMainMode = view.findViewById(R.id.toggle_main_mode);
        toggleCatType = view.findViewById(R.id.toggle_cat_type);
        layoutSummaryMode = view.findViewById(R.id.layout_summary_mode);
        layoutManageMode = view.findViewById(R.id.layout_manage_mode);

        tvCatEmpty = view.findViewById(R.id.tv_cat_empty);
        rvCategories = view.findViewById(R.id.rv_categories);

        rvManageCategories = view.findViewById(R.id.rv_manage_categories);
        fabAddCategory = view.findViewById(R.id.fab_add_category);

        // Setup Summary RecyclerView
        rvCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        summaryAdapter = new CategoryAdapter();
        rvCategories.setAdapter(summaryAdapter);

        // Setup Manage RecyclerView
        rvManageCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        manageAdapter = new ManageCategoryAdapter();
        rvManageCategories.setAdapter(manageAdapter);

        manageAdapter.setOnCategoryActionListener(new ManageCategoryAdapter.OnCategoryActionListener() {
            @Override
            public void onEdit(Kategori kategori) {
                AddEditCategoryBottomSheet bottomSheet = AddEditCategoryBottomSheet.newInstance(kategori);
                bottomSheet.show(getParentFragmentManager(), "AddEditCategoryBottomSheet");
            }

            @Override
            public void onDelete(Kategori kategori) {
                showDeleteCategoryDialog(kategori, -1);
            }
        });

        androidx.recyclerview.widget.ItemTouchHelper manageSwipeHelper = new androidx.recyclerview.widget.ItemTouchHelper(
                new com.catatDuit.app.utils.SwipeTouchHelper(new com.catatDuit.app.utils.SwipeTouchHelper.SwipeListener() {
                    @Override
                    public void onSwipeLeft(int position) {
                        Kategori k = manageAdapter.getItemAt(position);
                        if (k != null) {
                            if (k.isDefault()) {
                                manageAdapter.notifyItemChanged(position);
                                com.catatDuit.app.utils.CustomToast.showError(getContext(), "Kategori bawaan sistem tidak dapat dihapus");
                                return;
                            }
                            showDeleteCategoryDialog(k, position);
                        } else {
                            manageAdapter.notifyItemChanged(position);
                        }
                    }

                    @Override
                    public void onSwipeRight(int position) {
                        Kategori k = manageAdapter.getItemAt(position);
                        manageAdapter.notifyItemChanged(position);
                        if (k != null) {
                            AddEditCategoryBottomSheet bottomSheet = AddEditCategoryBottomSheet.newInstance(k);
                            bottomSheet.show(getParentFragmentManager(), "AddEditCategoryBottomSheet");
                        }
                    }
                })
        );
        manageSwipeHelper.attachToRecyclerView(rvManageCategories);

        // Mode switch listener
        toggleMainMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btn_mode_manage) {
                    layoutSummaryMode.setVisibility(View.GONE);
                    layoutManageMode.setVisibility(View.VISIBLE);
                } else {
                    layoutSummaryMode.setVisibility(View.VISIBLE);
                    layoutManageMode.setVisibility(View.GONE);
                }
            }
        });

        // Summary type listener
        toggleCatType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                loadSummaryCategories();
            }
        });

        fabAddCategory.setOnClickListener(v -> {
            AddEditCategoryBottomSheet bottomSheet = AddEditCategoryBottomSheet.newInstance(null);
            bottomSheet.show(getParentFragmentManager(), "AddEditCategoryBottomSheet");
        });

        observeData();
    }

    private void observeData() {
        loadSummaryCategories();

        kategoriViewModel.getAllKategori().observe(getViewLifecycleOwner(), list -> {
            manageAdapter.setCategories(list);
        });
    }

    private void loadSummaryCategories() {
        String tipe = toggleCatType.getCheckedButtonId() == R.id.btn_cat_income ? "pemasukan" : "pengeluaran";
        transaksiViewModel.getKategoriSummaries(tipe).observe(getViewLifecycleOwner(), this::updateSummaryList);
    }

    private void updateSummaryList(List<KategoriSummary> list) {
        summaryAdapter.setData(list);
        if (list == null || list.isEmpty()) {
            tvCatEmpty.setVisibility(View.VISIBLE);
            rvCategories.setVisibility(View.GONE);
        } else {
            tvCatEmpty.setVisibility(View.GONE);
            rvCategories.setVisibility(View.VISIBLE);
        }
    }

    private void showDeleteCategoryDialog(Kategori kategori, int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Hapus Kategori")
                .setMessage("Apakah Anda yakin ingin menghapus kategori '" + kategori.getNama() + "'?")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    kategoriViewModel.delete(kategori);
                    com.catatDuit.app.utils.CustomToast.showSuccess(getContext(), "Kategori berhasil dihapus");
                })
                .setNegativeButton("Batal", (dialog, which) -> {
                    if (position >= 0) {
                        manageAdapter.notifyItemChanged(position);
                    }
                })
                .setOnCancelListener(dialog -> {
                    if (position >= 0) {
                        manageAdapter.notifyItemChanged(position);
                    }
                })
                .show();
    }
}
