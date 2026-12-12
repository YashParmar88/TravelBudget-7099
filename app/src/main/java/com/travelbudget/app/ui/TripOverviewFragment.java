package com.travelbudget.app.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripOverviewBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

/**
 * TravelBudget - Trip Details Overview Tab
 * @author Yash Parmar
 */
public class TripOverviewFragment extends Fragment {

    public interface OverviewActions {
        void onActionEditTrip();
        void onActionCompleteOrReopenTrip();
        void onActionArchiveOrRestoreTrip();
        void onActionDeleteTrip();
    }

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private FragmentTripOverviewBinding binding;
    private TripDao tripDao;
    private SettlementDao settlementDao;
    private OverviewActions actions;
    private long tripId;

    public static TripOverviewFragment newInstance(long tripId) {
        TripOverviewFragment f = new TripOverviewFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OverviewActions) {
            actions = (OverviewActions) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripOverviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());
        settlementDao = new SettlementDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        binding.btnActionEditTrip.setOnClickListener(v -> {
            if (actions != null) actions.onActionEditTrip();
        });
        binding.btnActionCompleteTrip.setOnClickListener(v -> {
            if (actions != null) actions.onActionCompleteOrReopenTrip();
        });
        binding.btnActionArchiveTrip.setOnClickListener(v -> {
            if (actions != null) actions.onActionArchiveOrRestoreTrip();
        });
        binding.btnActionDeleteTrip.setOnClickListener(v -> {
            if (actions != null) actions.onActionDeleteTrip();
        });

        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    public void refreshData() {
        if (binding == null || tripDao == null || tripId <= 0) return;
        Trip trip = tripDao.getTripById(tripId);
        if (trip == null) return;

        if (trip.isGroup()) {
            int pendingCount = settlementDao.getPendingTransfers(tripId).size();
            binding.rowOverviewMembers.setVisibility(View.VISIBLE);
            binding.rowOverviewSettlements.setVisibility(View.VISIBLE);
            binding.tvOverviewMembers.setText(String.valueOf(trip.getMemberCount()));
            binding.tvOverviewPendingSettle.setText(String.valueOf(pendingCount));
            binding.tvActionEditLabel.setText("Edit trip & members");
        } else {
            binding.rowOverviewMembers.setVisibility(View.GONE);
            binding.rowOverviewSettlements.setVisibility(View.GONE);
            binding.tvActionEditLabel.setText("Edit trip");
        }

        binding.tvOverviewExpensesCount.setText(String.valueOf(trip.getExpenseCount()));

        int duration = Math.max(1, trip.getDurationDays());
        int daysPassed = trip.isCompleted() ? duration
                : Math.max(1, Math.min(duration,
                DateUtils.getDayNumber(trip.getStartDate(), System.currentTimeMillis())));
        long dailyAvgPaise = trip.getSpentPaise() / daysPassed;
        binding.tvOverviewDailyAvg.setText(MoneyUtils.format(dailyAvgPaise));

        binding.tvActionCompleteLabel.setText(trip.isCompleted() ? "Reopen trip" : "Mark as completed");
        binding.tvActionArchiveLabel.setText(trip.isArchived() ? "Restore trip" : "Archive trip");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}