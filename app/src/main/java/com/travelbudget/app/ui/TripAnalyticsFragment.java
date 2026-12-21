package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.AnalyticsDao;
import com.travelbudget.app.databinding.FragmentTripAnalyticsBinding;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Trip Analytics Tab (MPAndroidChart Donut & Daily Bar Charts)
 * @author Yash Parmar
 */
public class TripAnalyticsFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private FragmentTripAnalyticsBinding binding;
    private AnalyticsDao analyticsDao;
    private long tripId;

    public static TripAnalyticsFragment newInstance(long tripId) {
        TripAnalyticsFragment f = new TripAnalyticsFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripAnalyticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        analyticsDao = new AnalyticsDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        binding.btnOpenBudgetFromAnalytics.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), BudgetActivity.class);
            intent.putExtra(BudgetActivity.EXTRA_TRIP_ID, tripId);
            startActivity(intent);
        });

        loadAnalytics();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAnalytics();
    }

    public void loadAnalytics() {
        if (binding == null || analyticsDao == null || tripId <= 0) return;

        AnalyticsDao.TripAnalytics data = analyticsDao.getTripAnalytics(tripId);
        if (data.totalSpentPaise <= 0) {
            binding.cardAnalyticsEmpty.setVisibility(View.VISIBLE);
            binding.layoutAnalyticsContent.setVisibility(View.GONE);
            return;
        }
        binding.cardAnalyticsEmpty.setVisibility(View.GONE);
        binding.layoutAnalyticsContent.setVisibility(View.VISIBLE);

        renderPieChart(data.categorySpends);
        renderBarChart(data.dailySpends, data.highestDayPaise);

        binding.tvHighestDay.setText(data.highestDayLabel + " · " + MoneyUtils.format(data.highestDayPaise));
        binding.tvDailyAvg.setText(MoneyUtils.format(data.dailyAvgPaise));

        binding.tvPayUpi.setText(MoneyUtils.format(data.upiPaise));
        binding.tvPayCash.setText(MoneyUtils.format(data.cashPaise));
        binding.tvPayCard.setText(MoneyUtils.format(data.cardPaise));

        long diff = data.projectedTotalPaise - data.budgetPaise;
        String projTag = diff > 0
                ? " (Over by " + MoneyUtils.format(diff) + ")"
                : " (Under by " + MoneyUtils.format(Math.abs(diff)) + ")";
        binding.tvProjectedTotal.setText(MoneyUtils.format(data.projectedTotalPaise) + projTag);
        binding.tvProjectedTotal.setTextColor(ContextCompat.getColor(
                requireContext(), diff > 0 ? R.color.danger : R.color.success));
    }

    private void renderPieChart(List<AnalyticsDao.CategorySpend> spends) {
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        binding.layoutCategoryLegend.removeAllViews();

        int limit = Math.min(5, spends.size());
        long otherSum = 0L;
        for (int i = 0; i < spends.size(); i++) {
            AnalyticsDao.CategorySpend cs = spends.get(i);
            if (i < limit) {
                entries.add(new PieEntry(cs.amountPaise / 100f, cs.name));
                int col;
                try {
                    col = Color.parseColor(cs.color);
                } catch (Exception e) {
                    col = ContextCompat.getColor(requireContext(), R.color.primary);
                }
                colors.add(col);
                addLegendRow(cs.name.split(" ")[0], cs.amountPaise, col);
            } else {
                otherSum += cs.amountPaise;
            }
        }
        if (otherSum > 0) {
            int col = ContextCompat.getColor(requireContext(), R.color.palette_slate);
            entries.add(new PieEntry(otherSum / 100f, "Other"));
            colors.add(col);
            addLegendRow("Other", otherSum, col);
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setSliceSpace(2f);
        dataSet.setDrawValues(false);

        PieData pieData = new PieData(dataSet);
        binding.pieCategoryChart.setData(pieData);
        binding.pieCategoryChart.setDrawHoleEnabled(true);
        binding.pieCategoryChart.setHoleRadius(52f);
        binding.pieCategoryChart.setHoleColor(ContextCompat.getColor(requireContext(), R.color.card_bg));
        binding.pieCategoryChart.setDrawEntryLabels(false);
        binding.pieCategoryChart.getDescription().setEnabled(false);
        binding.pieCategoryChart.getLegend().setEnabled(false);
        binding.pieCategoryChart.animateY(400);
        binding.pieCategoryChart.invalidate();
    }

    private void addLegendRow(String label, long paise, int dotColor) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(3), 0, dp(3));

        View dot = new View(requireContext());
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dlp.gravity = android.view.Gravity.CENTER_VERTICAL;
        dlp.setMarginEnd(dp(6));
        dot.setLayoutParams(dlp);
        dot.setBackgroundColor(dotColor);

        TextView tvName = new TextView(requireContext());
        tvName.setText(label);
        tvName.setTextSize(12f);
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvAmt = new TextView(requireContext());
        tvAmt.setText(MoneyUtils.format(paise));
        tvAmt.setTextSize(12f);
        tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

        row.addView(dot);
        row.addView(tvName);
        row.addView(tvAmt);
        binding.layoutCategoryLegend.addView(row);
    }

    private void renderBarChart(List<AnalyticsDao.DaySpend> dailySpends, long highestPaise) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<Integer> barColors = new ArrayList<>();

        int primaryCol = ContextCompat.getColor(requireContext(), R.color.primary);
        int navyCol = ContextCompat.getColor(requireContext(), R.color.palette_navy);

        for (int i = 0; i < dailySpends.size(); i++) {
            AnalyticsDao.DaySpend ds = dailySpends.get(i);
            entries.add(new BarEntry(i, ds.amountPaise / 100f));
            labels.add(ds.label);
            barColors.add(ds.amountPaise > 0 && ds.amountPaise == highestPaise ? primaryCol : navyCol);
        }

        BarDataSet set = new BarDataSet(entries, "");
        set.setColors(barColors);
        set.setDrawValues(false);

        BarData barData = new BarData(set);
        barData.setBarWidth(0.55f);

        binding.barDailyChart.setData(barData);
        binding.barDailyChart.getDescription().setEnabled(false);
        binding.barDailyChart.getLegend().setEnabled(false);
        binding.barDailyChart.getAxisRight().setEnabled(false);
        binding.barDailyChart.getAxisLeft().setTextColor(
                ContextCompat.getColor(requireContext(), R.color.text_muted));
        binding.barDailyChart.getAxisLeft().setAxisMinimum(0f);
        binding.barDailyChart.getAxisLeft().setGridColor(
                ContextCompat.getColor(requireContext(), R.color.card_border));

        XAxis xAxis = binding.barDailyChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));

        binding.barDailyChart.setFitBars(true);
        binding.barDailyChart.animateY(400);
        binding.barDailyChart.invalidate();
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}