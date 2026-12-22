package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityCompleteTripBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;

/**
 * TravelBudget - Complete Trip Final Checklist Screen
 * @author Yash Parmar
 */
public class CompleteTripActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";

    private ActivityCompleteTripBinding binding;
    private TripDao tripDao;
    private SettlementDao settlementDao;
    private long tripId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityCompleteTripBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootCompleteTrip, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        settlementDao = new SettlementDao(this);
        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        if (tripId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadChecklist();
    }

    private void loadChecklist() {
        Trip trip = tripDao.getTripById(tripId);
        if (trip == null) {
            finish();
            return;
        }

        binding.tvCompleteTripName.setText(trip.getName());
        int totalDays = Math.max(1, trip.getDurationDays());
        int currentDay = Math.max(1, Math.min(totalDays,
                DateUtils.getDayNumber(trip.getStartDate(), System.currentTimeMillis())));
        binding.tvCompleteDayProgress.setText("Day " + currentDay + " of " + totalDays);

        int totalExpenses = trip.getExpenseCount();
        int linkedBills = tripDao.getLinkedBillsCountForTrip(tripId);
        int flaggedCount = tripDao.getFlaggedExpenseCountForTrip(tripId);
        int pendingSettle = trip.isGroup() ? settlementDao.getPendingTransfers(tripId).size() : 0;

        binding.tvBillsStatusCount.setText(linkedBills + " of " + totalExpenses);
        boolean billsOk = totalExpenses == 0 || linkedBills >= totalExpenses;
        binding.tvBillsBadge.setText(billsOk ? "Done" : (totalExpenses - linkedBills) + " missing");
        binding.tvBillsBadge.setTextColor(ContextCompat.getColor(
                this, billsOk ? R.color.success : R.color.warning_light));

        binding.tvFlaggedCount.setText(flaggedCount + " need review");
        boolean flaggedOk = flaggedCount == 0;
        binding.tvFlaggedBadge.setText(flaggedOk ? "Done" : "Fix");
        binding.tvFlaggedBadge.setTextColor(ContextCompat.getColor(
                this, flaggedOk ? R.color.success : R.color.danger));

        if (trip.isGroup()) {
            binding.rowPendingSettlements.setVisibility(View.VISIBLE);
            binding.tvPendingSettleCount.setText(pendingSettle + " payments");
            boolean settleOk = pendingSettle == 0;
            binding.tvPendingSettleBadge.setText(settleOk ? "Done" : "Open");
            binding.tvPendingSettleBadge.setTextColor(ContextCompat.getColor(
                    this, settleOk ? R.color.success : R.color.danger));
        } else {
            binding.rowPendingSettlements.setVisibility(View.GONE);
        }

        boolean allClear = billsOk && flaggedOk && (!trip.isGroup() || pendingSettle == 0);
        binding.btnCompleteNow.setText(allClear ? "Mark completed" : "Complete anyway");

        binding.btnReviewFlagged.setOnClickListener(v -> {
            Intent intent = new Intent(this, ExpenseReviewActivity.class);
            intent.putExtra(ExpenseReviewActivity.EXTRA_TRIP_ID, tripId);
            intent.putExtra(ExpenseReviewActivity.EXTRA_INITIAL_FILTER, Expense.REVIEW_FLAGGED);
            startActivity(intent);
        });

        binding.btnCompleteNow.setOnClickListener(v -> {
            tripDao.setTripStatus(tripId, Trip.STATUS_COMPLETED);
            Toast.makeText(this, "Trip marked as completed", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        });
    }
}