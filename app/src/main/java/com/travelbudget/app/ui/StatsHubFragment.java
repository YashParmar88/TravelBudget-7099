package com.travelbudget.app.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentStatsHubBinding;
import com.travelbudget.app.model.Trip;

import java.util.List;

/**
 * TravelBudget - Bottom Nav Stats Hub (Analytics | Personal vs Group | Smart Insights)
 * @author Yash Parmar
 */
public class StatsHubFragment extends Fragment {

    private static final int MODE_ANALYTICS = 0;
    private static final int MODE_PVG = 1;
    private static final int MODE_INSIGHTS = 2;

    private FragmentStatsHubBinding binding;
    private TripDao tripDao;
    private List<Trip> trips;
    private long selectedTripId = -1L;
    private int activeMode = MODE_ANALYTICS;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsHubBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());

        binding.tabStatsAnalytics.setOnClickListener(v -> { activeMode = MODE_ANALYTICS; renderMode(); });
        binding.tabStatsPvg.setOnClickListener(v -> { activeMode = MODE_PVG; renderMode(); });
        binding.tabStatsInsights.setOnClickListener(v -> { activeMode = MODE_INSIGHTS; renderMode(); });

        reloadTripsAndRender();
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadTripsAndRender();
    }

    private void reloadTripsAndRender() {
        if (binding == null || tripDao == null) return;
        trips = tripDao.getAllTrips(false);
        if (!trips.isEmpty() && selectedTripId <= 0) {
            selectedTripId = trips.get(0).getId();
        }
        renderMode();
    }

    private void renderMode() {
        styleChip(binding.tabStatsAnalytics, activeMode == MODE_ANALYTICS);
        styleChip(binding.tabStatsPvg, activeMode == MODE_PVG);
        styleChip(binding.tabStatsInsights, activeMode == MODE_INSIGHTS);

        binding.scrollStatsTripChips.setVisibility(
                activeMode == MODE_ANALYTICS && trips != null && !trips.isEmpty()
                        ? View.VISIBLE : View.GONE);

        if (activeMode == MODE_ANALYTICS) {
            renderTripChips();
            Fragment target = selectedTripId > 0
                    ? TripAnalyticsFragment.newInstance(selectedTripId)
                    : PlaceholderFragment.newInstance("No trips yet", "Create a trip to view charts & analytics.");
            showChild(target);
        } else if (activeMode == MODE_PVG) {
            showChild(new PersonalVsGroupFragment());
        } else {
            showChild(PlaceholderFragment.newInstance("Smart Insights",
                    "Forgotten Expense Detector, Budget Leak, Trip Comparison & Review coming on Day 20!"));
        }
    }

    private void renderTripChips() {
        binding.layoutStatsTripChips.removeAllViews();
        if (trips == null) return;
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
                renderMode();
            });
            binding.layoutStatsTripChips.addView(chip);
        }
    }

    private void showChild(Fragment f) {
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.statsChildContainer, f)
                .commit();
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(
                requireContext(), selected ? R.color.text_on_accent : R.color.text_primary));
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