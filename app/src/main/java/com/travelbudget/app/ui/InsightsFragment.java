package com.travelbudget.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentInsightsBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;
import com.travelbudget.app.utils.QuickAddSheet;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TravelBudget - Smart Insights (Forgotten Day Detector, Budget Leak Meter, Review & Compare)
 * @author Yash Parmar
 */
public class InsightsFragment extends Fragment {

    private FragmentInsightsBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;
    private List<Trip> trips;
    private long selectedTripId = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInsightsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());
        expenseDao = new ExpenseDao(requireContext());

        binding.rowInsightCompare.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CompareTripsActivity.class)));

        binding.rowInsightReview.setOnClickListener(v -> {
            if (selectedTripId <= 0) return;
            Intent intent = new Intent(requireContext(), ExpenseReviewActivity.class);
            intent.putExtra(ExpenseReviewActivity.EXTRA_TRIP_ID, selectedTripId);
            startActivity(intent);
        });

        binding.rowInsightQuickAdd.setOnClickListener(v ->
                QuickAddSheet.show(requireContext(), this::loadInsights));

        loadInsights();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadInsights();
    }

    public void loadInsights() {
        if (binding == null || tripDao == null) return;
        trips = tripDao.getAllTrips(false);
        if (trips.isEmpty()) {
            binding.cardInsightsEmpty.setVisibility(View.VISIBLE);
            binding.layoutInsightsBody.setVisibility(View.GONE);
            binding.scrollInsightsTripChips.setVisibility(View.GONE);
            return;
        }
        binding.cardInsightsEmpty.setVisibility(View.GONE);
        binding.layoutInsightsBody.setVisibility(View.VISIBLE);

        if (selectedTripId <= 0) {
            selectedTripId = trips.get(0).getId();
        }
        Trip selected = null;
        for (Trip t : trips) {
            if (t.getId() == selectedTripId) {
                selected = t;
                break;
            }
        }
        if (selected == null) {
            selected = trips.get(0);
            selectedTripId = selected.getId();
        }

        renderTripChips();

        // A) Forgotten Expense Detector (0-expense days up to today)
        List<Expense> expenses = expenseDao.getExpensesForTrip(selectedTripId);
        Set<Long> loggedDays = new HashSet<>();
        int flaggedCount = 0;
        int pendingCount = 0;
        for (Expense e : expenses) {
            loggedDays.add(DateUtils.startOfDay(e.getDateTime()));
            if (Expense.REVIEW_FLAGGED.equals(e.getReviewStatus())) flaggedCount++;
            else if (Expense.REVIEW_PENDING.equals(e.getReviewStatus())) pendingCount++;
        }

        long tripStart = DateUtils.startOfDay(selected.getStartDate());
        long todayStart = DateUtils.startOfDay(System.currentTimeMillis());
        long tripEndDay = DateUtils.startOfDay(selected.getEndDate());
        long checkEnd = Math.min(tripEndDay, todayStart);

        int missingDayNum = -1;
        long missingDayMs = 0L;
        if (checkEnd >= tripStart) {
            int checkDays = DateUtils.getTripDurationDays(tripStart, checkEnd);
            for (int d = 1; d <= checkDays; d++) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(tripStart);
                cal.add(Calendar.DAY_OF_MONTH, d - 1);
                long dayMs = DateUtils.startOfDay(cal.getTimeInMillis());
                if (!loggedDays.contains(dayMs)) {
                    missingDayNum = d;
                    missingDayMs = dayMs;
                    break;
                }
            }
        }

        final Trip activeTrip = selected;
        if (missingDayNum > 0) {
            binding.tvForgottenTitle.setText("Forgotten expense?");
            binding.tvForgottenTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_light));
            binding.tvForgottenDesc.setText("Day " + missingDayNum + " ("
                    + DateUtils.formatShortDate(missingDayMs) + ") has no expenses logged.");
            binding.btnAddMissedExpense.setVisibility(View.VISIBLE);
            final long targetMs = missingDayMs + 12L * 60L * 60L * 1000L;
            binding.btnAddMissedExpense.setOnClickListener(v -> {
                if (activeTrip.isCompleted()) {
                    Toast.makeText(requireContext(), "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(requireContext(), AddEditExpenseActivity.class);
                intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, activeTrip.getId());
                intent.putExtra(AddEditExpenseActivity.EXTRA_DEFAULT_DATE_MS, targetMs);
                startActivity(intent);
            });
        } else {
            binding.tvForgottenTitle.setText("All days logged!");
            binding.tvForgottenTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.success));
            binding.tvForgottenDesc.setText("Every day up to today has at least one expense recorded.");
            binding.btnAddMissedExpense.setVisibility(View.GONE);
        }

        // B) Budget Leak Detector
        long budget = Math.max(1L, selected.getEffectiveTotalBudgetPaise());
        long spent = selected.getSpentPaise();
        long remaining = budget - spent;
        int duration = Math.max(1, selected.getDurationDays());
        int daysPassed = selected.isCompleted() ? duration
                : Math.max(1, Math.min(duration, DateUtils.getDayNumber(selected.getStartDate(), System.currentTimeMillis())));
        long projected = (spent / daysPassed) * duration;
        long warnThreshold = (budget * selected.getWarnPercent()) / 100L;

        binding.tvLeakEstimated.setText(MoneyUtils.format(projected));
        long leakDiff = projected - budget;
        binding.tvLeakDiffLabel.setText(leakDiff >= 0 ? "Over budget by" : "Under budget by");
        binding.tvLeakDiffVal.setText(MoneyUtils.format(Math.abs(leakDiff)));
        binding.tvLeakDiffVal.setTextColor(ContextCompat.getColor(
                requireContext(), leakDiff > 0 ? R.color.danger : R.color.success));
        binding.tvLeakRemaining.setText(MoneyUtils.format(Math.max(0L, remaining)));

        int meterPct = (int) Math.min(100, Math.round((projected * 100.0) / budget));
        binding.progressLeakMeter.setProgress(meterPct);

        if (projected > budget) {
            binding.tvRiskBadge.setText("Danger");
            binding.tvRiskBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger));
            binding.progressLeakMeter.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.danger));
        } else if (projected >= warnThreshold) {
            binding.tvRiskBadge.setText("Warning");
            binding.tvRiskBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_light));
            binding.progressLeakMeter.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.warning));
        } else {
            binding.tvRiskBadge.setText("Safe");
            binding.tvRiskBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.success));
            binding.progressLeakMeter.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.success_dark));
        }

        // Subtitles
        if (trips.size() >= 2) {
            binding.tvInsightCompareSub.setText(trips.get(0).getName().split(" ")[0]
                    + " vs " + trips.get(1).getName().split(" ")[0]);
        } else {
            binding.tvInsightCompareSub.setText("Create 2+ trips to compare");
        }
        binding.tvInsightReviewSub.setText(flaggedCount + " flagged · " + pendingCount + " pending");
    }

    private void renderTripChips() {
        binding.scrollInsightsTripChips.setVisibility(trips.size() > 1 ? View.VISIBLE : View.GONE);
        binding.layoutInsightsTripChips.removeAllViews();
        for (Trip t : trips) {
            boolean sel = t.getId() == selectedTripId;
            TextView chip = new TextView(requireContext());
            chip.setText(t.getName());
            chip.setTextSize(12f);
            chip.setGravity(Gravity.CENTER);
            chip.setBackgroundResource(R.drawable.bg_chip_selector);
            chip.setSelected(sel);
            chip.setTextColor(ContextCompat.getColor(
                    requireContext(), sel ? R.color.text_on_accent : R.color.text_primary));
            chip.setPadding(dp(14), 0, dp(14), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
            lp.setMarginEnd(dp(8));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                selectedTripId = t.getId();
                loadInsights();
            });
            binding.layoutInsightsTripChips.addView(chip);
        }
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