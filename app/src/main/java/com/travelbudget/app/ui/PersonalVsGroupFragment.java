package com.travelbudget.app.ui;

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

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.AnalyticsDao;
import com.travelbudget.app.databinding.FragmentPersonalVsGroupBinding;
import com.travelbudget.app.utils.MoneyUtils;

/**
 * TravelBudget - Personal vs Group Trip Spending Comparison
 * @author Yash Parmar
 */
public class PersonalVsGroupFragment extends Fragment {

    private FragmentPersonalVsGroupBinding binding;
    private AnalyticsDao analyticsDao;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPersonalVsGroupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        analyticsDao = new AnalyticsDao(requireContext());
        loadStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        if (binding == null || analyticsDao == null) return;
        AnalyticsDao.PersonalVsGroupStats s = analyticsDao.getPersonalVsGroupStats();

        binding.tvPersonalTotal.setText(MoneyUtils.format(s.personalTotalPaise));
        binding.tvPersonalMeta.setText(s.personalTrips + " trips · "
                + MoneyUtils.format(s.personalAvgPerDayPaise) + "/day");

        binding.tvGroupTotal.setText(MoneyUtils.format(s.groupTotalPaise));
        binding.tvGroupMeta.setText(s.groupTrips + " trips · "
                + MoneyUtils.format(s.groupAvgPerDayPaise) + "/day");

        binding.layoutPvgCategories.removeAllViews();
        if (s.byCategory.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No expenses recorded yet.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
            binding.layoutPvgCategories.addView(empty);
        } else {
            long maxVal = 1L;
            int limit = Math.min(5, s.byCategory.size());
            for (int i = 0; i < limit; i++) {
                AnalyticsDao.CategoryCompare cc = s.byCategory.get(i);
                maxVal = Math.max(maxVal, Math.max(cc.firstPaise, cc.secondPaise));
            }
            for (int i = 0; i < limit; i++) {
                AnalyticsDao.CategoryCompare cc = s.byCategory.get(i);
                String shortCat = cc.categoryName.split(" ")[0];
                addBarRow(shortCat + " · Personal", cc.firstPaise, maxVal, R.color.accent);
                addBarRow(shortCat + " · Group", cc.secondPaise, maxVal, R.color.primary);
            }
        }

        if (s.personalTrips > 0 && s.groupTrips > 0) {
            long diff = s.groupAvgPerDayPaise - s.personalAvgPerDayPaise;
            if (diff > 0) {
                binding.tvPvgInsight.setText("Group trips cost " + MoneyUtils.format(diff) + " more per day on average.");
            } else if (diff < 0) {
                binding.tvPvgInsight.setText("Personal trips cost " + MoneyUtils.format(Math.abs(diff)) + " more per day on average.");
            } else {
                binding.tvPvgInsight.setText("Personal and Group trips have the same daily average.");
            }
        }
    }

    private void addBarRow(String label, long valuePaise, long maxVal, int colorRes) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView tvLbl = new TextView(requireContext());
        tvLbl.setText(label);
        tvLbl.setTextSize(13f);
        tvLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        tvLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvAmt = new TextView(requireContext());
        tvAmt.setText(MoneyUtils.format(valuePaise));
        tvAmt.setTextSize(13f);
        tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

        row.addView(tvLbl);
        row.addView(tvAmt);

        LinearProgressIndicator bar = new LinearProgressIndicator(requireContext());
        bar.setMax(100);
        bar.setProgress((int) Math.min(100, Math.round((valuePaise * 100.0) / maxVal)));
        bar.setTrackColor(ContextCompat.getColor(requireContext(), R.color.surface_input));
        bar.setIndicatorColor(ContextCompat.getColor(requireContext(), colorRes));
        bar.setTrackCornerRadius(dp(4));
        bar.setTrackThickness(dp(5));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.bottomMargin = dp(8);
        bar.setLayoutParams(bLp);

        binding.layoutPvgCategories.addView(row);
        binding.layoutPvgCategories.addView(bar);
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