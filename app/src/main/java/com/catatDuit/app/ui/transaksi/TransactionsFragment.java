package com.catatDuit.app.ui.transaksi;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Transaksi;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.List;

public class TransactionsFragment extends Fragment {

    private TransaksiViewModel viewModel;
    private EditText etSearch;
    private MaterialButtonToggleGroup toggleFilter;
    private TextView tvEmptyList;
    private RecyclerView rvTransactions;
    private TransaksiAdapter adapter;

    // Track the currently active LiveData so we can stop observing it before switching
    private LiveData<List<Transaksi>> currentLiveData;
    private final Observer<List<Transaksi>> transactionObserver = this::updateList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_transactions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TransaksiViewModel.class);

        etSearch = view.findViewById(R.id.et_search);
        toggleFilter = view.findViewById(R.id.toggle_filter);
        tvEmptyList = view.findViewById(R.id.tv_empty_list);
        rvTransactions = view.findViewById(R.id.rv_all_transactions);

        rvTransactions.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TransaksiAdapter();
        rvTransactions.setAdapter(adapter);

        adapter.setOnItemClickListener(transaksi -> {
            AddTransactionBottomSheet bottomSheet = AddTransactionBottomSheet.newInstanceForEdit(transaksi);
            bottomSheet.show(getParentFragmentManager(), "AddTransactionBottomSheetEdit");
        });
        adapter.setOnItemLongClickListener(this::showDeleteDialog);

        androidx.recyclerview.widget.ItemTouchHelper itemTouchHelper = new androidx.recyclerview.widget.ItemTouchHelper(
                new com.catatDuit.app.utils.SwipeTouchHelper(new com.catatDuit.app.utils.SwipeTouchHelper.SwipeListener() {
                    @Override
                    public void onSwipeLeft(int position) {
                        Transaksi t = adapter.getItemAt(position);
                        if (t != null) {
                            showDeleteConfirmationDialog(t, position);
                        } else {
                            adapter.notifyItemChanged(position);
                        }
                    }

                    @Override
                    public void onSwipeRight(int position) {
                        Transaksi t = adapter.getItemAt(position);
                        adapter.notifyItemChanged(position);
                        if (t != null) {
                            AddTransactionBottomSheet bottomSheet = AddTransactionBottomSheet.newInstanceForEdit(t);
                            bottomSheet.show(getParentFragmentManager(), "AddTransactionBottomSheetEdit");
                        }
                    }
                })
        );
        itemTouchHelper.attachToRecyclerView(rvTransactions);

        view.findViewById(R.id.btn_open_map).setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(requireContext(), com.catatDuit.app.ui.maps.MapsExpenseActivity.class);
            startActivity(intent);
        });

        setupSearchAndFilter();
        loadAllTransactions();
    }

    private void setupSearchAndFilter() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilterAndSearch();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        toggleFilter.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                applyFilterAndSearch();
            }
        });
    }

    private void loadAllTransactions() {
        observeLiveData(viewModel.getAllTransaksi());
    }

    /**
     * Switches the active observer to a new LiveData source.
     * Removes the old observer first to prevent multiple observers stacking up,
     * which was the root cause of transactions not appearing in history.
     */
    private void observeLiveData(LiveData<List<Transaksi>> newLiveData) {
        if (currentLiveData != null && currentLiveData != newLiveData) {
            currentLiveData.removeObserver(transactionObserver);
        }
        currentLiveData = newLiveData;
        currentLiveData.observe(getViewLifecycleOwner(), transactionObserver);
    }

    private void applyFilterAndSearch() {
        String query = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
        int checkedId = toggleFilter.getCheckedButtonId();
        boolean hasQuery = !query.isEmpty();
        boolean hasFilter = checkedId == R.id.btn_filter_income || checkedId == R.id.btn_filter_expense;

        if (!hasQuery && !hasFilter) {
            observeLiveData(viewModel.getAllTransaksi());
            return;
        }

        LiveData<List<Transaksi>> source;
        if (hasFilter && checkedId == R.id.btn_filter_income) {
            source = viewModel.getTransaksiByTipe("pemasukan");
        } else if (hasFilter && checkedId == R.id.btn_filter_expense) {
            source = viewModel.getTransaksiByTipe("pengeluaran");
        } else {
            source = viewModel.getAllTransaksi();
        }

        if (hasQuery) {
            // Filter client-side dari source yang sudah di-filter tipe
            final String lowerQuery = query.toLowerCase();
            observeLiveData(source);
            if (source.getValue() != null) {
                List<Transaksi> filtered = new ArrayList<>();
                for (Transaksi t : source.getValue()) {
                    if ((t.getCatatan() != null && t.getCatatan().toLowerCase().contains(lowerQuery)) ||
                            (t.getKategori() != null && t.getKategori().toLowerCase().contains(lowerQuery))) {
                        filtered.add(t);
                    }
                }
                updateList(filtered);
            }
        } else {
            observeLiveData(source);
        }
    }

    private void updateList(List<Transaksi> list) {
        if (list == null || list.isEmpty()) {
            tvEmptyList.setVisibility(View.VISIBLE);
            rvTransactions.setVisibility(View.GONE);
        } else {
            tvEmptyList.setVisibility(View.GONE);
            rvTransactions.setVisibility(View.VISIBLE);
            adapter.setTransactions(list);
        }
    }

    private void showDeleteDialog(Transaksi transaksi) {
        showDeleteConfirmationDialog(transaksi, -1);
    }

    private void showDeleteConfirmationDialog(Transaksi transaksi, int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Hapus Transaksi")
                .setMessage("Apakah Anda yakin ingin menghapus transaksi (" + transaksi.getKategori() + " - " + com.catatDuit.app.utils.CurrencyUtils.formatRupiah(transaksi.getJumlah()) + ")?")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    viewModel.delete(transaksi, new com.catatDuit.app.data.repository.TransaksiRepository.TransactionCallback() {
                        @Override
                        public void onSuccess() {
                            com.catatDuit.app.utils.CustomToast.showSuccess(getContext(), "Transaksi berhasil dihapus");
                        }
                        @Override
                        public void onError(String error) {
                            com.catatDuit.app.utils.CustomToast.showError(getContext(), "Gagal menghapus: " + error);
                        }
                    });
                })
                .setNegativeButton("Batal", (dialog, which) -> {
                    if (position >= 0) {
                        adapter.notifyItemChanged(position);
                    }
                })
                .setOnCancelListener(dialog -> {
                    if (position >= 0) {
                        adapter.notifyItemChanged(position);
                    }
                })
                .show();
    }
}
