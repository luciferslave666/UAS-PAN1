package com.catatDuit.app.ui.dashboard;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Transaksi;
import com.catatDuit.app.data.repository.AuthRepository;
import com.catatDuit.app.ui.scanner.ReceiptScannerActivity;
import com.catatDuit.app.ui.transaksi.AddTransactionBottomSheet;
import com.catatDuit.app.ui.transaksi.TransaksiAdapter;
import com.catatDuit.app.ui.transaksi.TransaksiViewModel;
import com.catatDuit.app.utils.CurrencyUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;
import java.util.Calendar;

public class DashboardFragment extends Fragment {

    private TransaksiViewModel viewModel;
    private TextView tvTotalSaldo, tvTotalPemasukan, tvTotalPengeluaran, tvEmptyState;
    private TextView tvKursValue, tvFinancialTips, tvSeeAll;
    private View cardAvatar;
    private RecyclerView rvRecent;
    private TransaksiAdapter adapter;
    // Field tunggal — tidak buat ulang setiap render
    private com.catatDuit.app.data.local.session.SessionManager session;

    private final ActivityResultLauncher<Intent> scannerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    double amount = data.getDoubleExtra(ReceiptScannerActivity.EXTRA_AMOUNT, 0);
                    String merchant = data.getStringExtra(ReceiptScannerActivity.EXTRA_MERCHANT);
                    String category = data.getStringExtra(ReceiptScannerActivity.EXTRA_CATEGORY);

                    AddTransactionBottomSheet bottomSheet = AddTransactionBottomSheet.newInstance(amount, merchant, category);
                    bottomSheet.show(getParentFragmentManager(), "AddTransactionBottomSheetScanner");
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TransaksiViewModel.class);
        // Inisialisasi sekali, reuse di seluruh fragment lifecycle
        session = new com.catatDuit.app.data.local.session.SessionManager(requireContext());

        tvTotalSaldo = view.findViewById(R.id.tv_total_saldo);
        tvTotalPemasukan = view.findViewById(R.id.tv_total_pemasukan);
        tvTotalPengeluaran = view.findViewById(R.id.tv_total_pengeluaran);
        tvEmptyState = view.findViewById(R.id.tv_empty_state);
        tvKursValue = view.findViewById(R.id.tv_kurs_value);
        tvFinancialTips = view.findViewById(R.id.tv_financial_tips);
        tvSeeAll = view.findViewById(R.id.tv_see_all);
        cardAvatar = view.findViewById(R.id.card_avatar);
        rvRecent = view.findViewById(R.id.rv_recent_transactions);

        TextView tvGreeting = view.findViewById(R.id.tv_greeting);
        if (tvGreeting != null) {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("EEE, d MMM, yyyy", java.util.Locale.US);
            tvGreeting.setText(sdf.format(new java.util.Date()).toUpperCase());
        }

        rvRecent.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TransaksiAdapter();
        rvRecent.setAdapter(adapter);

        adapter.setOnItemClickListener(transaksi -> {
            AddTransactionBottomSheet bottomSheet = AddTransactionBottomSheet.newInstanceForEdit(transaksi);
            bottomSheet.show(getParentFragmentManager(), "AddTransactionBottomSheetEdit");
        });

        androidx.recyclerview.widget.ItemTouchHelper itemTouchHelper = new androidx.recyclerview.widget.ItemTouchHelper(
                new com.catatDuit.app.utils.SwipeTouchHelper(new com.catatDuit.app.utils.SwipeTouchHelper.SwipeListener() {
                    @Override
                    public void onSwipeLeft(int position) {
                        Transaksi t = adapter.getItemAt(position);
                        if (t != null) {
                            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                    .setTitle("Hapus Transaksi")
                                    .setMessage("Apakah Anda yakin ingin menghapus transaksi (" + t.getKategori() + " - " + com.catatDuit.app.utils.CurrencyUtils.formatRupiah(t.getJumlah()) + ")?")
                                    .setPositiveButton("Hapus", (dialog, which) -> {
                                        viewModel.delete(t, new com.catatDuit.app.data.repository.TransaksiRepository.TransactionCallback() {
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
                                    .setNegativeButton("Batal", (dialog, which) -> adapter.notifyItemChanged(position))
                                    .setOnCancelListener(dialog -> adapter.notifyItemChanged(position))
                                    .show();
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
        itemTouchHelper.attachToRecyclerView(rvRecent);

        View btnOpenMap = view.findViewById(R.id.btn_open_map);
        if (btnOpenMap != null) {
            btnOpenMap.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), com.catatDuit.app.ui.maps.MapsExpenseActivity.class);
                startActivity(intent);
            });
        }

        ImageView btnToggleBalance = view.findViewById(R.id.btn_toggle_balance);
        if (btnToggleBalance != null) {
            btnToggleBalance.setOnClickListener(v -> {
                isBalanceVisible = !isBalanceVisible;
                btnToggleBalance.setImageResource(isBalanceVisible ? R.drawable.ic_visibility : R.drawable.ic_visibility_off);
                updateSaldoDisplay();
            });
        }

        view.findViewById(R.id.btn_add_manual).setOnClickListener(v -> showAddBottomSheet());

        view.findViewById(R.id.btn_scan_receipt).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ReceiptScannerActivity.class);
            scannerLauncher.launch(intent);
        });

        if (tvSeeAll != null) {
            tvSeeAll.setOnClickListener(v -> navigateToTab(v, R.id.nav_transactions));
        }

        if (cardAvatar != null) {
            cardAvatar.setOnClickListener(v -> navigateToTab(v, R.id.nav_profile));
        }

        observeViewModel();
        loadExchangeRate();
        loadFinancialTip();
        bindAvatarHeader(view);
    }

    private void navigateToTab(View v, int navId) {
        try {
            Navigation.findNavController(v).navigate(navId);
        } catch (Exception e) {
            if (getActivity() != null) {
                BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_nav);
                if (bottomNav != null) bottomNav.setSelectedItemId(navId);
            }
        }
    }

    private void bindAvatarHeader(View view) {
        TextView tvAvatarInitials = view.findViewById(R.id.tv_avatar_initials);
        ImageView imgAvatarPhoto = view.findViewById(R.id.img_avatar_photo);

        AuthRepository authRepo = new AuthRepository(requireContext());
        String photoUriStr = authRepo.getProfilePhotoUri();
        String name = authRepo.getDisplayName();

        com.catatDuit.app.utils.AvatarUtils.bindAvatar(getContext(), name, photoUriStr, imgAvatarPhoto, tvAvatarInitials);
    }

    private void loadExchangeRate() {
        if (tvKursValue == null) return;
        com.catatDuit.app.data.network.RetrofitClient.getApiService().getLatestRates().enqueue(
                new retrofit2.Callback<com.catatDuit.app.data.network.model.ExchangeRateResponse>() {
                    @Override
                    public void onResponse(@NonNull retrofit2.Call<com.catatDuit.app.data.network.model.ExchangeRateResponse> call,
                                           @NonNull retrofit2.Response<com.catatDuit.app.data.network.model.ExchangeRateResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            com.catatDuit.app.data.network.model.ExchangeRateResponse body = response.body();
                            if (body.getRates() != null && body.getRates().containsKey("IDR")) {
                                double idrRate = body.getRates().get("IDR");
                                String formatted = String.format("Rp %,.0f", idrRate);
                                tvKursValue.setText(formatted);
                                return;
                            }
                        }
                        tvKursValue.setText("Gagal memuat");
                    }

                    @Override
                    public void onFailure(@NonNull retrofit2.Call<com.catatDuit.app.data.network.model.ExchangeRateResponse> call,
                                          @NonNull Throwable t) {
                        tvKursValue.setText("Offline");
                    }
                }
        );
    }

    private void loadFinancialTip() {
        if (tvFinancialTips == null) return;
        String tip = com.catatDuit.app.utils.FinancialTipsUtils.getRandomTip();
        tvFinancialTips.setText("Tips Keuangan: " + tip);
    }

    private boolean isBalanceVisible = true;
    private double currentSaldo = 0.0;
    private double currentMonthlyExpense = 0.0;

    private void updateSaldoDisplay() {
        if (tvTotalSaldo != null) {
            if (isBalanceVisible) {
                tvTotalSaldo.setText(CurrencyUtils.formatRupiah(currentSaldo));
            } else {
                tvTotalSaldo.setText("••••••••");
            }
        }
    }

    private void observeViewModel() {
        viewModel.getSaldo().observe(getViewLifecycleOwner(), saldo -> {
            currentSaldo = saldo != null ? saldo : 0.0;
            updateSaldoDisplay();
        });

        viewModel.getTotalPemasukan().observe(getViewLifecycleOwner(), pem -> {
            double p = pem != null ? pem : 0.0;
            tvTotalPemasukan.setText(CurrencyUtils.formatRupiah(p));
        });

        viewModel.getTotalPengeluaran().observe(getViewLifecycleOwner(), peng -> {
            double p = peng != null ? peng : 0.0;
            tvTotalPengeluaran.setText(CurrencyUtils.formatRupiah(p));
        });

        viewModel.getTotalByTipeAndPeriod("pengeluaran", getStartOfCurrentMonth(), System.currentTimeMillis())
                .observe(getViewLifecycleOwner(), pengeluaranBulanan -> {
                    currentMonthlyExpense = pengeluaranBulanan != null ? pengeluaranBulanan : 0.0;
                    updateMonthlyBudgetWidget(currentMonthlyExpense);
                });

        viewModel.getAllTransaksi().observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                tvEmptyState.setVisibility(View.VISIBLE);
                rvRecent.setVisibility(View.GONE);
            } else {
                tvEmptyState.setVisibility(View.GONE);
                rvRecent.setVisibility(View.VISIBLE);
                List<Transaksi> recentList = list.size() > 5 ? list.subList(0, 5) : list;
                adapter.setTransactions(recentList);
            }
        });
    }

    private void showAddBottomSheet() {
        AddTransactionBottomSheet bottomSheet = new AddTransactionBottomSheet();
        bottomSheet.show(getParentFragmentManager(), "AddTransactionBottomSheet");
    }

    @Override
    public void onResume() {
        super.onResume();
        // The budget can be changed from the Profile screen without recreating this fragment.
        updateMonthlyBudgetWidget(currentMonthlyExpense);
    }

    private long getStartOfCurrentMonth() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private void updateMonthlyBudgetWidget(double totalPengeluaran) {
        if (getView() == null) return;
        TextView tvPercent = getView().findViewById(R.id.tv_budget_percent);
        TextView tvDetail = getView().findViewById(R.id.tv_budget_detail);
        TextView tvBadge = getView().findViewById(R.id.tv_budget_status_badge);
        com.google.android.material.progressindicator.LinearProgressIndicator progressBar = getView().findViewById(R.id.progress_budget);

        if (tvPercent == null || progressBar == null) return;

        double budgetLimit = session.getMonthlyBudget();
        if (budgetLimit <= 0) {
            progressBar.setProgress(0);
            tvPercent.setText("—");
            if (tvDetail != null) tvDetail.setText("Atur anggaran bulanan di menu Profil");
            if (tvBadge != null) {
                tvBadge.setText("Belum Diatur");
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.nothing_text_muted));
                tvBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        androidx.core.content.ContextCompat.getColor(requireContext(), R.color.nothing_dark_surface)));
            }
            return;
        }

        int percent = (int) Math.min(100, Math.round((totalPengeluaran / budgetLimit) * 100));
        tvPercent.setText(percent + "%");
        progressBar.setProgress(percent);

        String detailText = "Terpakai " + CurrencyUtils.formatRupiah(totalPengeluaran) + " dari " + CurrencyUtils.formatRupiah(budgetLimit);
        if (tvDetail != null) tvDetail.setText(detailText);

        if (tvBadge != null) {
            if (percent >= 100) {
                tvBadge.setText("Melebihi Limit");
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.expense_red));
                tvBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.expense_red_bg)));

                // FIX: Throttle notifikasi — hanya kirim sekali per hari agar tidak spam setiap UI render
                if (session.isBudgetAlertEnabled() && shouldSendBudgetNotifToday()) {
                    com.catatDuit.app.utils.NotificationScheduler.showNotification(
                            requireContext(),
                            com.catatDuit.app.utils.NotificationScheduler.CHANNEL_BUDGET_ID,
                            1002,
                            "⚠️ Peringatan Budget Melampaui Limit!",
                            "Pengeluaran bulan ini telah mencapai " + CurrencyUtils.formatRupiah(totalPengeluaran) + " (melebihi limit " + CurrencyUtils.formatRupiah(budgetLimit) + ")"
                    );
                    markBudgetNotifSentToday();
                }
            } else if (percent >= 80) {
                tvBadge.setText("Mendekati Limit");
                // FIX: Gunakan R.color bukan hardcode hex
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.warning_orange));
                tvBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        androidx.core.content.ContextCompat.getColor(requireContext(), R.color.warning_orange_bg)));
            } else {
                tvBadge.setText("Aman");
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.income_green));
                tvBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.income_green_bg)));
            }
        }
    }

    /** Cek apakah notifikasi budget belum dikirim hari ini */
    private boolean shouldSendBudgetNotifToday() {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("budget_notif", android.content.Context.MODE_PRIVATE);
        long lastSent = prefs.getLong("lastBudgetNotifDay", 0L);
        java.util.Calendar today = java.util.Calendar.getInstance();
        today.set(java.util.Calendar.HOUR_OF_DAY, 0);
        today.set(java.util.Calendar.MINUTE, 0);
        today.set(java.util.Calendar.SECOND, 0);
        today.set(java.util.Calendar.MILLISECOND, 0);
        return lastSent < today.getTimeInMillis();
    }

    /** Tandai bahwa notifikasi budget sudah dikirim hari ini */
    private void markBudgetNotifSentToday() {
        requireContext().getSharedPreferences("budget_notif", android.content.Context.MODE_PRIVATE)
                .edit()
                .putLong("lastBudgetNotifDay", System.currentTimeMillis())
                .apply();
    }
}
