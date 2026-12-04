package com.travelbudget.app.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.travelbudget.app.adapters.TripAdapter;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentHomeBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Dashboard (Home) Fragment
 * @author Yash Parmar
 */
public class HomeFragment extends Fragment {

    public interface DashboardListener {
        void onOpenTripsTab();
        void onQuickCreateTrip(String tripType);
        void onOpenTripDetails(Trip trip);
        void onOpenSearch();
        void onOpenNotifications();
    }

    private FragmentHomeBinding binding;
    private TripDao tripDao;
    private TripAdapter adapter;
    private DashboardListener listener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof DashboardListener) {
            listener = (DashboardListener) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());

        adapter = new TripAdapter(new TripAdapter.OnTripListener() {
            @Override
            public void onTripClick(Trip trip) {
                if (listener != null) {
                    listener.onOpenTripDetails(trip);
                }
            }

            @Override
            public void onTripLongClick(Trip trip) {
                if (listener != null) {
                    listener.onOpenTripsTab();
                }
            }
        });

        binding.rvRecentTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentTrips.setAdapter(adapter);

        binding.tvGreeting.setText(DateUtils.getGreeting());

        binding.btnPersonalTrip.setOnClickListener(v -> {
            if (listener != null) listener.onQuickCreateTrip(Trip.TYPE_PERSONAL);
        });
        binding.btnGroupTrip.setOnClickListener(v -> {
            if (listener != null) listener.onQuickCreateTrip(Trip.TYPE_GROUP);
        });
        binding.btnEmptyCreateTrip.setOnClickListener(v -> {
            if (listener != null) listener.onQuickCreateTrip(Trip.TYPE_PERSONAL);
        });
        binding.tvSeeAll.setOnClickListener(v -> {
            if (listener != null) listener.onOpenTripsTab();
        });
        binding.btnSearch.setOnClickListener(v -> {
            if (listener != null) listener.onOpenSearch();
        });
        binding.btnNotifications.setOnClickListener(v -> {
            if (listener != null) listener.onOpenNotifications();
        });

        refreshDashboard();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshDashboard();
    }

    public void refreshDashboard() {
        if (binding == null || tripDao == null) {
            return;
        }

        binding.tvGreeting.setText(DateUtils.getGreeting());
        TripDao.DashboardStats stats = tripDao.getDashboardStats();

        binding.tvTotalSpent.setText(MoneyUtils.format(stats.totalSpentPaise));
        binding.tvMonthAndAvg.setText("This month "
                + MoneyUtils.format(stats.thisMonthSpentPaise)
                + " · Avg per trip "
                + MoneyUtils.format(stats.avgPerTripPaise));

        binding.tvStatTrips.setText(stats.totalTrips + (stats.totalTrips == 1 ? " trip" : " trips"));
        binding.tvStatActive.setText(stats.activeTrips + " active");
        binding.tvStatCompleted.setText(stats.completedTrips + " completed");

        List<Trip> trips = tripDao.getAllTrips(false);
        if (trips.isEmpty()) {
            binding.cardEmptyTrips.setVisibility(View.VISIBLE);
            binding.rvRecentTrips.setVisibility(View.GONE);
            binding.tvSeeAll.setVisibility(View.GONE);
        } else {
            binding.cardEmptyTrips.setVisibility(View.GONE);
            binding.rvRecentTrips.setVisibility(View.VISIBLE);
            binding.tvSeeAll.setVisibility(View.VISIBLE);
            int limit = Math.min(5, trips.size());
            adapter.submitList(trips.subList(0, limit));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}