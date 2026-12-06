package com.travelbudget.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.adapters.TripAdapter;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripsBinding;
import com.travelbudget.app.model.Trip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * TravelBudget - My Trips Screen (Search, Filter, Sort, Swipe, Multi-Select)
 * @author Yash Parmar
 */
public class TripsFragment extends Fragment {

    public interface TripsListener {
        void onBackToHome();
        void onTripSelected(Trip trip);
    }

    private static final int FILTER_ALL = 0;
    private static final int FILTER_ACTIVE = 1;
    private static final int FILTER_COMPLETED = 2;
    private static final int FILTER_PERSONAL = 3;
    private static final int FILTER_GROUP = 4;

    private static final int SORT_NEWEST = 0;
    private static final int SORT_OLDEST = 1;
    private static final int SORT_HIGHEST = 2;

    private FragmentTripsBinding binding;
    private TripDao tripDao;
    private TripAdapter adapter;
    private TripsListener listener;

    private final List<Trip> allTrips = new ArrayList<>();
    private final Set<Long> selectedIds = new HashSet<>();
    private int currentFilter = FILTER_ALL;
    private int currentSort = SORT_NEWEST;
    private String searchQuery = "";
    private boolean multiSelectMode = false;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof TripsListener) {
            listener = (TripsListener) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());

        adapter = new TripAdapter(new TripAdapter.OnTripListener() {
            @Override
            public void onTripClick(Trip trip) {
                if (multiSelectMode) {
                    toggleSelection(trip.getId());
                } else if (listener != null) {
                    listener.onTripSelected(trip);
                }
            }

            @Override
            public void onTripLongClick(Trip trip) {
                if (!multiSelectMode) {
                    multiSelectMode = true;
                }
                toggleSelection(trip.getId());
            }
        });

        binding.rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTrips.setAdapter(adapter);
        attachSwipeHelper();

        binding.btnBackHome.setOnClickListener(v -> {
            if (listener != null) listener.onBackToHome();
        });

        binding.btnSortTop.setOnClickListener(v -> showSortDialog());
        binding.tvSortLabel.setOnClickListener(v -> showSortDialog());

        setupFilters();
        setupSearch();
        setupMultiSelectActions();

        loadTrips();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTrips();
    }

    private void setupFilters() {
        binding.chipAll.setOnClickListener(v -> { currentFilter = FILTER_ALL; applyFiltersAndSort(); });
        binding.chipActive.setOnClickListener(v -> { currentFilter = FILTER_ACTIVE; applyFiltersAndSort(); });
        binding.chipCompleted.setOnClickListener(v -> { currentFilter = FILTER_COMPLETED; applyFiltersAndSort(); });
        binding.chipPersonal.setOnClickListener(v -> { currentFilter = FILTER_PERSONAL; applyFiltersAndSort(); });
        binding.chipGroup.setOnClickListener(v -> { currentFilter = FILTER_GROUP; applyFiltersAndSort(); });
        binding.chipArchived.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ArchivedActivity.class)));
    }

    private void setupSearch() {
        binding.etSearchTrips.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ENGLISH) : "";
                applyFiltersAndSort();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupMultiSelectActions() {
        binding.btnMultiCancel.setOnClickListener(v -> exitMultiSelect());

        binding.btnMultiArchive.setOnClickListener(v -> {
            if (selectedIds.isEmpty()) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Archive " + selectedIds.size() + " trips?")
                    .setMessage("You can restore them from Archived trips.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Archive", (d, w) -> {
                        for (Long id : selectedIds) {
                            tripDao.setTripArchived(id, true);
                        }
                        exitMultiSelect();
                        loadTrips();
                    })
                    .show();
        });

        binding.btnMultiDelete.setOnClickListener(v -> {
            if (selectedIds.isEmpty()) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete " + selectedIds.size() + " trips?")
                    .setMessage("All expenses, bills and settlements will be removed.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        for (Long id : selectedIds) {
                            tripDao.deleteTrip(id);
                        }
                        exitMultiSelect();
                        loadTrips();
                    })
                    .show();
        });
    }

    private void attachSwipeHelper() {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                if (pos < 0 || pos >= adapter.getItemCount()) return;
                Trip trip = adapter.getItemAt(pos);
                adapter.notifyItemChanged(pos); // Snap back until confirmed

                if (direction == ItemTouchHelper.LEFT) {
                    confirmDeleteTrip(trip);
                } else {
                    confirmArchiveTrip(trip);
                }
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(binding.rvTrips);
    }

    private void confirmArchiveTrip(Trip trip) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Archive this trip?")
                .setMessage("You can restore \"" + trip.getName() + "\" from Archived trips.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Archive", (d, w) -> {
                    tripDao.setTripArchived(trip.getId(), true);
                    Toast.makeText(requireContext(), "Trip archived", Toast.LENGTH_SHORT).show();
                    loadTrips();
                })
                .show();
    }

    private void confirmDeleteTrip(Trip trip) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete this trip?")
                .setMessage("All expenses, bills and settlements of \"" + trip.getName() + "\" will be removed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    tripDao.deleteTrip(trip.getId());
                    Toast.makeText(requireContext(), "Trip deleted", Toast.LENGTH_SHORT).show();
                    loadTrips();
                })
                .show();
    }

    private void toggleSelection(long tripId) {
        if (selectedIds.contains(tripId)) {
            selectedIds.remove(tripId);
        } else {
            selectedIds.add(tripId);
        }
        if (selectedIds.isEmpty()) {
            exitMultiSelect();
        } else {
            binding.headerNormal.setVisibility(View.GONE);
            binding.cardMultiSelect.setVisibility(View.VISIBLE);
            binding.tvSelectedCount.setText(selectedIds.size() + " selected");
            adapter.setSelectedIds(selectedIds);
        }
    }

    private void exitMultiSelect() {
        multiSelectMode = false;
        selectedIds.clear();
        binding.cardMultiSelect.setVisibility(View.GONE);
        binding.headerNormal.setVisibility(View.VISIBLE);
        adapter.setSelectedIds(selectedIds);
    }

    private void showSortDialog() {
        String[] options = {"Newest", "Oldest", "Highest spend"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Sort trips")
                .setSingleChoiceItems(options, currentSort, (dialog, which) -> {
                    currentSort = which;
                    binding.tvSortLabel.setText("Sort: " + options[which]);
                    applyFiltersAndSort();
                    dialog.dismiss();
                })
                .show();
    }

    public void loadTrips() {
        if (binding == null || tripDao == null) return;
        allTrips.clear();
        allTrips.addAll(tripDao.getAllTrips(false));
        applyFiltersAndSort();
    }

    private void applyFiltersAndSort() {
        updateChipVisuals();

        List<Trip> filtered = new ArrayList<>();
        for (Trip t : allTrips) {
            if (currentFilter == FILTER_ACTIVE && t.isCompleted()) continue;
            if (currentFilter == FILTER_COMPLETED && !t.isCompleted()) continue;
            if (currentFilter == FILTER_PERSONAL && t.isGroup()) continue;
            if (currentFilter == FILTER_GROUP && !t.isGroup()) continue;

            if (!searchQuery.isEmpty()) {
                String name = t.getName() != null ? t.getName().toLowerCase(Locale.ENGLISH) : "";
                String dest = t.getDestination() != null ? t.getDestination().toLowerCase(Locale.ENGLISH) : "";
                if (!name.contains(searchQuery) && !dest.contains(searchQuery)) continue;
            }
            filtered.add(t);
        }

        Collections.sort(filtered, (a, b) -> {
            if (currentSort == SORT_OLDEST) {
                return Long.compare(a.getCreatedAt(), b.getCreatedAt());
            } else if (currentSort == SORT_HIGHEST) {
                return Long.compare(b.getSpentPaise(), a.getSpentPaise());
            } else {
                return Long.compare(b.getCreatedAt(), a.getCreatedAt());
            }
        });

        binding.tvTripCount.setText(filtered.size() + (filtered.size() == 1 ? " trip" : " trips"));
        if (filtered.isEmpty()) {
            binding.cardEmptyFilter.setVisibility(View.VISIBLE);
            binding.rvTrips.setVisibility(View.GONE);
        } else {
            binding.cardEmptyFilter.setVisibility(View.GONE);
            binding.rvTrips.setVisibility(View.VISIBLE);
            adapter.submitList(filtered);
        }
    }

    private void updateChipVisuals() {
        styleChip(binding.chipAll, currentFilter == FILTER_ALL);
        styleChip(binding.chipActive, currentFilter == FILTER_ACTIVE);
        styleChip(binding.chipCompleted, currentFilter == FILTER_COMPLETED);
        styleChip(binding.chipPersonal, currentFilter == FILTER_PERSONAL);
        styleChip(binding.chipGroup, currentFilter == FILTER_GROUP);
        styleChip(binding.chipArchived, false);
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}