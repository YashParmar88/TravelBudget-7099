package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.AnalyticsDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityCompareTripsBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Compare Two Trips (Petrol, Hotel, Food, Other & Avg/Day)
 * @author Yash Parmar
 */
public class CompareTripsActivity extends AppCompatActivity {

    private ActivityCompareTripsBinding binding;
    private TripDao tripDao;
    private AnalyticsDao analyticsDao;
    private List<Trip> trips;
    private int indexA = 0;
    private int indexB = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityCompareTripsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootCompareTrips, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        analyticsDao = new AnalyticsDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        trips = tripDao.getAllTrips(false);
        if (trips.size() < 2) {
            binding.cardNeedTwoTrips.setVisibility(View.VISIBLE);
            binding.layoutCompareContent.setVisibility(View.GONE);
            binding.btnPickTripA.setVisibility(View.GONE);
            binding.btnPickTripB.setVisibility(View.GONE);
            return;
        }

        binding.btnPickTripA.setSelected(true);
        binding.btnPickTripA.setTextColor(ContextCompat.getColor(this, R.color.text_on_accent));
        binding.btnPickTripB.setSelected(false);
        binding.btnPickTripB.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        binding.btnPickTripA.setOnClickListener(v -> pickTrip(true));
        binding.btnPickTripB.setOnClickListener(v -> pickTrip(false));

        renderComparison();
    }

    private void pickTrip(boolean isA) {
        String[] names = new String[trips.size()];
        for (int i = 0; i < trips.size(); i++) names[i] = trips.get(i).getName();
        new AlertDialog.Builder(this)
                .setTitle(isA ? "Select first trip" : "Select second trip")
                .setItems(names, (d, which) -> {
                    if (isA) indexA = which;
                    else indexB = which;
                    renderComparison();
                })
                .show();
    }

    private void renderComparison() {
        Trip a = trips.get(indexA);
        Trip b = trips.get(indexB);

        binding.btnPickTripA.setText(a.getName() + " ▾");
        binding.btnPickTripB.setText(b.getName() + " ▾");

        long avgA = a.getSpentPaise() / Math.max(1, a.getDurationDays());
        long avgB = b.getSpentPaise() / Math.max(1, b.getDurationDays());

        if (avgA >= avgB) {
            binding.tvCompareHeroLabel.setText(avgA == avgB ? "Equal daily cost" : "More expensive");
            binding.tvCompareWinner.setText(a.getName());
            binding.tvCompareAvgLine.setText(MoneyUtils.format(avgA) + "/day vs " + MoneyUtils.format(avgB) + "/day");
            binding.tvCompareSummary.setText(a.getName() + " costs "
                    + MoneyUtils.format(avgA - avgB) + " more per day.");
        } else {
            binding.tvCompareHeroLabel.setText("More expensive");
            binding.tvCompareWinner.setText(b.getName());
            binding.tvCompareAvgLine.setText(MoneyUtils.format(avgB) + "/day vs " + MoneyUtils.format(avgA) + "/day");
            binding.tvCompareSummary.setText(b.getName() + " costs "
                    + MoneyUtils.format(avgB - avgA) + " more per day.");
        }

        long[] buckA = analyticsDao.getFourBucketSpend(a.getId());
        long[] buckB = analyticsDao.getFourBucketSpend(b.getId());
        String[] bucketNames = {"Petrol", "Hotel", "Food", "Other"};

        long maxVal = 1L;
        for (int i = 0; i < 4; i++) {
            maxVal = Math.max(maxVal, Math.max(buckA[i], buckB[i]));
        }

        binding.layoutCompareBuckets.removeAllViews();
        String shortA = a.getName().split(" ")[0];
        String shortB = b.getName().split(" ")[0];
        for (int i = 0; i < 4; i++) {
            addBucketBar(bucketNames[i] + " · " + shortA, buckA[i], maxVal, R.color.primary);
            addBucketBar(bucketNames[i] + " · " + shortB, buckB[i], maxVal, R.color.accent);
        }
    }

    private void addBucketBar(String label, long paise, long maxVal, int colorRes) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextSize(13f);
        tvLbl.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        tvLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvAmt = new TextView(this);
        tvAmt.setText(MoneyUtils.format(paise));
        tvAmt.setTextSize(13f);
        tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAmt.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        row.addView(tvLbl);
        row.addView(tvAmt);

        LinearProgressIndicator bar = new LinearProgressIndicator(this);
        bar.setMax(100);
        bar.setProgress((int) Math.min(100, Math.round((paise * 100.0) / maxVal)));
        bar.setTrackColor(ContextCompat.getColor(this, R.color.surface_input));
        bar.setIndicatorColor(ContextCompat.getColor(this, colorRes));
        bar.setTrackCornerRadius(dp(4));
        bar.setTrackThickness(dp(5));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.bottomMargin = dp(8);
        bar.setLayoutParams(bLp);

        binding.layoutCompareBuckets.addView(row);
        binding.layoutCompareBuckets.addView(bar);
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}