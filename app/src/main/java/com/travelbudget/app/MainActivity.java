package com.travelbudget.app;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityMainBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.ui.AppLockActivity;
import com.travelbudget.app.ui.CreateEditTripActivity;
import com.travelbudget.app.ui.HomeFragment;
import com.travelbudget.app.ui.PlaceholderFragment;
import com.travelbudget.app.ui.TripsFragment;
import com.travelbudget.app.utils.NotificationsSheet;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - Main Floating Bottom Nav Shell & Auto-Lock Host
 * @author Yash Parmar
 */
public class MainActivity extends AppCompatActivity
        implements HomeFragment.DashboardListener, TripsFragment.TripsListener {

    private static final int TAB_HOME = 0;
    private static final int TAB_TRIPS = 1;
    private static final int TAB_STATS = 2;
    private static final int TAB_SETTINGS = 3;

    private ActivityMainBinding binding;
    private TripDao tripDao;
    private int currentTab = TAB_HOME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        tripDao = new TripDao(this);
        setupWindowInsets();
        setupBottomNav();

        if (savedInstanceState == null) {
            selectTab(TAB_HOME);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (SecurityUtils.needsUnlock(tripDao)) {
            Intent intent = new Intent(this, AppLockActivity.class);
            intent.putExtra(AppLockActivity.EXTRA_UNLOCK_ONLY, true);
            startActivity(intent);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) {
            SecurityUtils.markBackgrounded();
        }
    }

    private void setupWindowInsets() {
        final int baseNavMargin = dpToPx(12);
        final int baseFabMargin = dpToPx(26);

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.fragmentContainer.setPadding(bars.left, bars.top, bars.right, 0);

            ViewGroup.MarginLayoutParams navLp =
                    (ViewGroup.MarginLayoutParams) binding.bottomNavBar.getLayoutParams();
            navLp.bottomMargin = baseNavMargin + bars.bottom;
            binding.bottomNavBar.setLayoutParams(navLp);

            ViewGroup.MarginLayoutParams fabLp =
                    (ViewGroup.MarginLayoutParams) binding.fabAddExpense.getLayoutParams();
            fabLp.bottomMargin = baseFabMargin + bars.bottom;
            binding.fabAddExpense.setLayoutParams(fabLp);

            return insets;
        });
    }

    private void setupBottomNav() {
        binding.navHome.setOnClickListener(v -> selectTab(TAB_HOME));
        binding.navTrips.setOnClickListener(v -> selectTab(TAB_TRIPS));
        binding.navStats.setOnClickListener(v -> selectTab(TAB_STATS));
        binding.navSettings.setOnClickListener(v -> selectTab(TAB_SETTINGS));

        binding.fabAddExpense.setOnClickListener(v ->
                Toast.makeText(this, "Quick Add Expense (Coming on Day 10)", Toast.LENGTH_SHORT).show()
        );
    }

    private void selectTab(int tab) {
        currentTab = tab;
        Fragment target;
        if (tab == TAB_HOME) {
            target = new HomeFragment();
        } else if (tab == TAB_TRIPS) {
            target = new TripsFragment();
        } else if (tab == TAB_STATS) {
            target = PlaceholderFragment.newInstance("Stats & Insights", "Budget, Charts & Smart Insights coming on Day 18–20");
        } else {
            target = PlaceholderFragment.newInstance("Settings", "App lock, Appearance, Backup & Export coming on Day 23");
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, target)
                .commit();

        updateNavHighlight(tab);
    }

    private void updateNavHighlight(int activeTab) {
        int activeColor = ContextCompat.getColor(this, R.color.accent);
        int mutedColor = ContextCompat.getColor(this, R.color.text_muted);

        styleTab(binding.ivNavHome, binding.tvNavHome, activeTab == TAB_HOME ? activeColor : mutedColor);
        styleTab(binding.ivNavTrips, binding.tvNavTrips, activeTab == TAB_TRIPS ? activeColor : mutedColor);
        styleTab(binding.ivNavStats, binding.tvNavStats, activeTab == TAB_STATS ? activeColor : mutedColor);
        styleTab(binding.ivNavSettings, binding.tvNavSettings, activeTab == TAB_SETTINGS ? activeColor : mutedColor);
    }

    private void styleTab(ImageView icon, TextView label, int color) {
        icon.setColorFilter(color);
        label.setTextColor(color);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onOpenTripsTab() {
        selectTab(TAB_TRIPS);
    }

    @Override
    public void onBackToHome() {
        selectTab(TAB_HOME);
    }

    @Override
    public void onQuickCreateTrip(String tripType) {
        Intent intent = new Intent(this, CreateEditTripActivity.class);
        intent.putExtra(CreateEditTripActivity.EXTRA_TRIP_TYPE, tripType);
        startActivity(intent);
    }

    @Override
    public void onOpenTripDetails(Trip trip) {
        // Day 9 par full Trip Details khulega; abhi Edit Trip test karne ke liye khol rahe hain
        Intent intent = new Intent(this, CreateEditTripActivity.class);
        intent.putExtra(CreateEditTripActivity.EXTRA_TRIP_ID, trip.getId());
        startActivity(intent);
    }

    @Override
    public void onTripSelected(Trip trip) {
        onOpenTripDetails(trip);
    }

    @Override
    public void onOpenSearch() {
        Toast.makeText(this, "Global Search (Coming on Day 22)", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onOpenNotifications() {
        NotificationsSheet.show(this);
    }
}