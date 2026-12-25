package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityTripDetailsBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.BudgetAlertHelper;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

/**
 * TravelBudget - Trip Details Host with 8 Horizontal Tabs & Budget Trigger
 * @author Yash Parmar
 */
public class TripDetailsActivity extends AppCompatActivity
        implements TripOverviewFragment.OverviewActions {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";

    private static final int TAB_OVERVIEW = 0;
    private static final int TAB_EXPENSES = 1;
    private static final int TAB_MEMBERS = 2;
    private static final int TAB_BILLS = 3;
    private static final int TAB_TIMELINE = 4;
    private static final int TAB_ANALYTICS = 5;
    private static final int TAB_SETTLEMENT = 6;
    private static final int TAB_REPORT = 7;

    private ActivityTripDetailsBinding binding;
    private TripDao tripDao;
    private long tripId;
    private Trip trip;
    private int activeTab = TAB_OVERVIEW;

    private final ActivityResultLauncher<Intent> addExpenseLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), res -> {
                if (res.getResultCode() == RESULT_OK) {
                    BudgetAlertHelper.checkAndShowAlertIfNeeded(this, tripId);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityTripDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootTripDetails, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        if (tripId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnTripMenu.setOnClickListener(this::showTopMenu);

        binding.heroTripCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, BudgetActivity.class);
            intent.putExtra(BudgetActivity.EXTRA_TRIP_ID, tripId);
            startActivity(intent);
        });

        binding.fabTripAddExpense.setOnClickListener(v -> {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(this, "Completed trip is locked. Reopen to add expenses.", Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(this, AddEditExpenseActivity.class);
                intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId);
                addExpenseLauncher.launch(intent);
            }
        });

        setupTabClicks();
        loadTripAndRefreshTab();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTripAndRefreshTab();
    }

    public void refreshHeaderFromChild() {
        refreshHeaderOnly();
    }

    private void loadTripAndRefreshTab() {
        refreshHeaderOnly();
        if (trip != null) {
            selectTab(activeTab);
        }
    }

    private void refreshHeaderOnly() {
        trip = tripDao.getTripById(tripId);
        if (trip == null) {
            finish();
            return;
        }

        binding.tvHeaderTitle.setText(trip.getName());
        binding.tvTripSubMeta.setText(
                trip.getDestination() + " · " + DateUtils.formatDateRange(trip.getStartDate(), trip.getEndDate()));
        binding.tvHeroSpent.setText(MoneyUtils.format(trip.getSpentPaise()));

        int duration = Math.max(1, trip.getDurationDays());
        int currentDay = Math.max(1, Math.min(duration,
                DateUtils.getDayNumber(trip.getStartDate(), System.currentTimeMillis())));
        String dayPart = trip.isCompleted()
                ? ("Completed · " + duration + " days")
                : ("Day " + currentDay + " of " + duration);
        binding.tvHeroBudgetDay.setText(
                "of " + MoneyUtils.format(trip.getEffectiveTotalBudgetPaise()) + " · " + dayPart);

        int pct = trip.getBudgetUsedPercent();
        binding.progressTripHero.setProgress(Math.min(100, Math.max(0, pct)));
        int barColor = pct >= 100
                ? ContextCompat.getColor(this, R.color.danger)
                : (pct >= trip.getWarnPercent()
                   ? ContextCompat.getColor(this, R.color.warning_light)
                   : ContextCompat.getColor(this, R.color.accent));
        binding.progressTripHero.setIndicatorColor(barColor);

        try {
            GradientDrawable heroBg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#0F2A5F"), Color.parseColor(trip.getCoverColor())}
            );
            heroBg.setCornerRadius(dp(18));
            binding.heroTripCard.setBackground(heroBg);
        } catch (Exception ignored) {
        }

        binding.tabMembers.setVisibility(trip.isGroup() ? View.VISIBLE : View.GONE);
        binding.tabSettlement.setVisibility(trip.isGroup() ? View.VISIBLE : View.GONE);
        binding.fabTripAddExpense.setVisibility(trip.isCompleted() ? View.GONE : View.VISIBLE);
    }

    private void setupTabClicks() {
        binding.tabOverview.setOnClickListener(v -> selectTab(TAB_OVERVIEW));
        binding.tabExpenses.setOnClickListener(v -> selectTab(TAB_EXPENSES));
        binding.tabMembers.setOnClickListener(v -> selectTab(TAB_MEMBERS));
        binding.tabBills.setOnClickListener(v -> selectTab(TAB_BILLS));
        binding.tabTimeline.setOnClickListener(v -> selectTab(TAB_TIMELINE));
        binding.tabAnalytics.setOnClickListener(v -> selectTab(TAB_ANALYTICS));
        binding.tabSettlement.setOnClickListener(v -> selectTab(TAB_SETTLEMENT));
        binding.tabReport.setOnClickListener(v -> selectTab(TAB_REPORT));
    }

    private void selectTab(int tab) {
        activeTab = tab;
        Fragment target;
        if (tab == TAB_OVERVIEW) {
            target = TripOverviewFragment.newInstance(tripId);
        } else if (tab == TAB_EXPENSES) {
            target = TripExpensesFragment.newInstance(tripId);
        } else if (tab == TAB_MEMBERS) {
            target = TripMembersFragment.newInstance(tripId);
        } else if (tab == TAB_BILLS) {
            target = TripBillsFragment.newInstance(tripId);
        } else if (tab == TAB_TIMELINE) {
            target = TripTimelineFragment.newInstance(tripId);
        } else if (tab == TAB_ANALYTICS) {
            target = TripAnalyticsFragment.newInstance(tripId);
        } else if (tab == TAB_SETTLEMENT) {
            target = TripSettlementFragment.newInstance(tripId);
        } else {
            target = TripReportFragment.newInstance(tripId);
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.tripTabContainer, target)
                .commit();

        styleTab(binding.tabOverview, tab == TAB_OVERVIEW);
        styleTab(binding.tabExpenses, tab == TAB_EXPENSES);
        styleTab(binding.tabMembers, tab == TAB_MEMBERS);
        styleTab(binding.tabBills, tab == TAB_BILLS);
        styleTab(binding.tabTimeline, tab == TAB_TIMELINE);
        styleTab(binding.tabAnalytics, tab == TAB_ANALYTICS);
        styleTab(binding.tabSettlement, tab == TAB_SETTLEMENT);
        styleTab(binding.tabReport, tab == TAB_REPORT);
    }

    private void styleTab(TextView tabView, boolean selected) {
        tabView.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        tabView.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private void showTopMenu(View anchor) {
        if (trip == null) return;
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, trip.isGroup() ? "Edit trip & members" : "Edit trip");
        popup.getMenu().add(0, 2, 1, trip.isCompleted() ? "Reopen trip" : "Mark as completed");
        popup.getMenu().add(0, 3, 2, trip.isArchived() ? "Restore trip" : "Archive trip");
        popup.getMenu().add(0, 4, 3, "Delete trip");
        popup.getMenu().add(0, 5, 4, "Saved PDF reports");
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) onActionEditTrip();
            else if (id == 2) onActionCompleteOrReopenTrip();
            else if (id == 3) onActionArchiveOrRestoreTrip();
            else if (id == 4) onActionDeleteTrip();
            else if (id == 5) startActivity(new Intent(this, ReportsActivity.class));
            return true;
        });
        popup.show();
    }

    @Override
    public void onActionEditTrip() {
        if (trip == null) return;
        if (trip.isCompleted()) {
            Toast.makeText(this, "Completed trip is locked. Reopen it first to edit.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, CreateEditTripActivity.class);
        intent.putExtra(CreateEditTripActivity.EXTRA_TRIP_ID, tripId);
        startActivity(intent);
    }

    @Override
    public void onActionCompleteOrReopenTrip() {
        if (trip == null) return;
        if (trip.isCompleted()) {
            tripDao.setTripStatus(tripId, Trip.STATUS_ACTIVE);
            Toast.makeText(this, "Trip reopened", Toast.LENGTH_SHORT).show();
            loadTripAndRefreshTab();
        } else {
            Intent intent = new Intent(this, CompleteTripActivity.class);
            intent.putExtra(CompleteTripActivity.EXTRA_TRIP_ID, tripId);
            startActivity(intent);
        }
    }

    @Override
    public void onActionArchiveOrRestoreTrip() {
        if (trip == null) return;
        if (trip.isArchived()) {
            tripDao.setTripArchived(tripId, false);
            Toast.makeText(this, "Trip restored", Toast.LENGTH_SHORT).show();
            loadTripAndRefreshTab();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Archive this trip?")
                    .setMessage("You can restore it from Archived trips.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Archive", (d, w) -> {
                        tripDao.setTripArchived(tripId, true);
                        Toast.makeText(this, "Trip archived", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .show();
        }
    }

    @Override
    public void onActionDeleteTrip() {
        if (trip == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Delete this trip?")
                .setMessage("All expenses, bills and settlements will be removed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    tripDao.deleteTrip(tripId);
                    Toast.makeText(this, "Trip deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}