package com.catatDuit.app.ui.analytics;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.catatDuit.app.R;
import com.catatDuit.app.data.model.KategoriSummary;
import com.catatDuit.app.data.repository.KategoriRepository;
import com.catatDuit.app.ui.transaksi.TransaksiViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AnalyticsFragment extends Fragment {

    private TransaksiViewModel viewModel;
    private PieChart pieChart;
    private BarChart barChart;
    private MaterialButtonToggleGroup togglePeriod;
    private MaterialButtonToggleGroup togglePieType;

    private double barPemasukan = 0.0;
    private double barPengeluaran = 0.0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_analytics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TransaksiViewModel.class);

        pieChart = view.findViewById(R.id.pie_chart);
        barChart = view.findViewById(R.id.bar_chart);
        togglePeriod = view.findViewById(R.id.toggle_period);
        togglePieType = view.findViewById(R.id.toggle_pie_type);

        setupPieChartStyle();
        setupBarChartStyle();

        togglePeriod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                loadCharts();
            }
        });

        togglePieType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                loadPieChartData();
            }
        });

        loadCharts();
    }

    private void loadCharts() {
        loadPieChartData();
        loadBarChartData();
    }

    private long[] getDateRangeForPeriod() {
        int checkedId = togglePeriod.getCheckedButtonId();
        Calendar cal = Calendar.getInstance();
        long endDate = cal.getTimeInMillis();
        long startDate;

        if (checkedId == R.id.btn_period_daily) {
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            startDate = cal.getTimeInMillis();
        } else if (checkedId == R.id.btn_period_weekly) {
            cal.add(Calendar.DAY_OF_YEAR, -7);
            startDate = cal.getTimeInMillis();
        } else { // Bulanan (default)
            cal.add(Calendar.DAY_OF_YEAR, -30);
            startDate = cal.getTimeInMillis();
        }

        return new long[]{startDate, endDate};
    }

    private void setupPieChartStyle() {
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setExtraOffsets(5, 10, 5, 5);
        pieChart.setDragDecelerationFrictionCoef(0.95f);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.parseColor("#121212"));
        pieChart.setTransparentCircleRadius(61f);
        pieChart.setDrawEntryLabels(false);
        pieChart.setEntryLabelColor(Color.WHITE);
        pieChart.setNoDataTextColor(Color.WHITE);
        pieChart.getLegend().setEnabled(true);
        pieChart.getLegend().setTextColor(Color.WHITE);
        pieChart.getLegend().setWordWrapEnabled(true);
    }

    private void setupBarChartStyle() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.getAxisRight().setEnabled(false);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.BLACK);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"Pemasukan", "Pengeluaran"}));

        barChart.getAxisLeft().setTextColor(Color.BLACK);
        barChart.getAxisLeft().setGridColor(Color.parseColor("#E5E5E5"));
        barChart.getLegend().setEnabled(false);
    }

    private void loadPieChartData() {
        String tipe = togglePieType.getCheckedButtonId() == R.id.btn_pie_income ? "pemasukan" : "pengeluaran";
        long[] range = getDateRangeForPeriod();

        viewModel.getKategoriSummariesByPeriod(tipe, range[0], range[1]).observe(getViewLifecycleOwner(), summaries -> {
            if (summaries == null || summaries.isEmpty()) {
                pieChart.clear();
                pieChart.setNoDataText("• BELUM ADA DATA TRANSAKSI •");
                pieChart.setNoDataTextColor(Color.WHITE);
                return;
            }

            List<PieEntry> entries = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();

            for (KategoriSummary summary : summaries) {
                entries.add(new PieEntry((float) summary.getTotalAmount(), summary.getKategori()));
                colors.add(KategoriRepository.getDefaultColorForCategory(summary.getKategori()));
            }

            PieDataSet dataSet = new PieDataSet(entries, "");
            dataSet.setSliceSpace(3f);
            dataSet.setSelectionShift(5f);
            dataSet.setColors(colors);

            PieData data = new PieData(dataSet);
            data.setValueTextSize(11f);
            data.setValueTextColor(Color.WHITE);
            data.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return String.format("%.0f%%", value);
                }
            });

            pieChart.setData(data);
            pieChart.invalidate();
        });
    }

    private void loadBarChartData() {
        long[] range = getDateRangeForPeriod();

        viewModel.getTotalByTipeAndPeriod("pemasukan", range[0], range[1])
                .observe(getViewLifecycleOwner(), pem -> {
                    barPemasukan = pem != null ? pem : 0.0;
                    renderBarChart();
                });

        viewModel.getTotalByTipeAndPeriod("pengeluaran", range[0], range[1])
                .observe(getViewLifecycleOwner(), peng -> {
                    barPengeluaran = peng != null ? peng : 0.0;
                    renderBarChart();
                });
    }

    private void renderBarChart() {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0f, (float) barPemasukan));
        entries.add(new BarEntry(1f, (float) barPengeluaran));

        BarDataSet dataSet = new BarDataSet(entries, "Total");
        dataSet.setColors(new int[]{
                Color.parseColor("#00C853"), // Neon Income Green
                Color.parseColor("#FF0033")  // Nothing Red
        });
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.BLACK);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.5f);

        barChart.setData(data);
        barChart.invalidate();
    }
}
