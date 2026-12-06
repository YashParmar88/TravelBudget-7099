package com.travelbudget.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.travelbudget.app.adapters.ArchivedTripAdapter;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityArchivedBinding;
import com.travelbudget.app.model.Trip;

import java.util.List;

/**
 * TravelBudget - Archived Trips Screen (Restore / Delete)
 * @author Yash Parmar
 */
public class ArchivedActivity extends AppCompatActivity {

    private ActivityArchivedBinding binding;
    private TripDao tripDao;
    private ArchivedTripAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityArchivedBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootArchived, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dpToPx(18), bars.top + dpToPx(18),
                    bars.right + dpToPx(18), bars.bottom + dpToPx(18));
            return insets;
        });

        tripDao = new TripDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new ArchivedTripAdapter(new ArchivedTripAdapter.OnArchivedActionListener() {
            @Override
            public void onRestore(Trip trip) {
                tripDao.setTripArchived(trip.getId(), false);
                Toast.makeText(ArchivedActivity.this, "Trip restored", Toast.LENGTH_SHORT).show();
                loadArchived();
            }

            @Override
            public void onDelete(Trip trip) {
                new AlertDialog.Builder(ArchivedActivity.this)
                        .setTitle("Delete this trip?")
                        .setMessage("All expenses, bills and settlements of \"" + trip.getName() + "\" will be removed.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (d, w) -> {
                            tripDao.deleteTrip(trip.getId());
                            Toast.makeText(ArchivedActivity.this, "Trip deleted", Toast.LENGTH_SHORT).show();
                            loadArchived();
                        })
                        .show();
            }
        });

        binding.rvArchivedTrips.setLayoutManager(new LinearLayoutManager(this));
        binding.rvArchivedTrips.setAdapter(adapter);
        loadArchived();
    }

    private void loadArchived() {
        List<Trip> list = tripDao.getAllTrips(true);
        if (list.isEmpty()) {
            binding.cardEmptyArchived.setVisibility(View.VISIBLE);
            binding.rvArchivedTrips.setVisibility(View.GONE);
        } else {
            binding.cardEmptyArchived.setVisibility(View.GONE);
            binding.rvArchivedTrips.setVisibility(View.VISIBLE);
            adapter.submitList(list);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}