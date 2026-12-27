package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityExportDataBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.ExportManager;

import java.util.List;
import java.util.Locale;

/**
 * TravelBudget - Export Trip Data (CSV / PDF / JSON)
 * @author Yash Parmar
 */
public class ExportDataActivity extends AppCompatActivity {

    private ActivityExportDataBinding binding;
    private TripDao tripDao;
    private List<Trip> trips;

    private String format = "CSV";
    private boolean allTrips = false;
    private int selectedTripIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityExportDataBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootExportData, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        trips = tripDao.getAllTrips(false);
        if (trips.isEmpty()) allTrips = true;

        binding.btnBack.setOnClickListener(v -> finish());

        binding.chipFmtCsv.setOnClickListener(v -> { format = "CSV"; updateUi(); });
        binding.chipFmtPdf.setOnClickListener(v -> { format = "PDF"; updateUi(); });
        binding.chipFmtJson.setOnClickListener(v -> { format = "JSON"; updateUi(); });

        binding.chipScopeOne.setOnClickListener(v -> { allTrips = false; updateUi(); });
        binding.chipScopeAll.setOnClickListener(v -> { allTrips = true; updateUi(); });

        binding.tvPickExportTrip.setOnClickListener(v -> showTripPicker());
        binding.switchExpPhotos.setOnCheckedChangeListener((b, c) -> updateUi());

        binding.btnExportShareNow.setOnClickListener(v -> {
            long targetTripId = (!allTrips && !trips.isEmpty())
                    ? trips.get(selectedTripIndex).getId() : -1L;
            ExportManager.exportAndShare(
                    this, format, targetTripId, binding.switchExpSettlements.isChecked());
        });

        updateUi();
    }

    private void showTripPicker() {
        if (trips.isEmpty()) return;
        String[] names = new String[trips.size()];
        for (int i = 0; i < trips.size(); i++) names[i] = trips.get(i).getName();
        new AlertDialog.Builder(this)
                .setTitle("Select trip to export")
                .setItems(names, (d, which) -> {
                    selectedTripIndex = which;
                    updateUi();
                })
                .show();
    }

    private void updateUi() {
        styleChip(binding.chipFmtCsv, "CSV".equals(format));
        styleChip(binding.chipFmtPdf, "PDF".equals(format));
        styleChip(binding.chipFmtJson, "JSON".equals(format));

        styleChip(binding.chipScopeOne, !allTrips);
        styleChip(binding.chipScopeAll, allTrips);

        if (!allTrips && !trips.isEmpty()) {
            binding.tvPickExportTrip.setVisibility(View.VISIBLE);
            binding.tvPickExportTrip.setText("Trip: " + trips.get(selectedTripIndex).getName() + " ▾");
        } else {
            binding.tvPickExportTrip.setVisibility(View.GONE);
        }

        int expCount = 0;
        if (allTrips) {
            for (Trip t : trips) expCount += t.getExpenseCount();
        } else if (!trips.isEmpty()) {
            expCount = trips.get(selectedTripIndex).getExpenseCount();
        }

        binding.tvExpCountSummary.setText(String.valueOf(expCount));
        long estBytes = Math.max(1024L, expCount * 220L + (binding.switchExpPhotos.isChecked() ? expCount * 65000L : 0L));
        String sizeStr = estBytes >= 1024 * 1024
                ? String.format(Locale.ENGLISH, "%.1f MB", estBytes / (1024f * 1024f))
                : (estBytes / 1024) + " KB";
        binding.tvExpSizeSummary.setText(sizeStr);
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(
                this, selected ? R.color.text_on_accent : R.color.text_primary));
    }
}