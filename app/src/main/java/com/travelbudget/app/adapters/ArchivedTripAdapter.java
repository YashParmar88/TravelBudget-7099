package com.travelbudget.app.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.databinding.ItemArchivedTripBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Adapter for Archived Trips (Restore / Delete)
 * @author Yash Parmar
 */
public class ArchivedTripAdapter extends RecyclerView.Adapter<ArchivedTripAdapter.ViewHolder> {

    public interface OnArchivedActionListener {
        void onRestore(Trip trip);
        void onDelete(Trip trip);
    }

    private final List<Trip> items = new ArrayList<>();
    private final OnArchivedActionListener listener;

    public ArchivedTripAdapter(OnArchivedActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Trip> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemArchivedTripBinding binding = ItemArchivedTripBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Trip trip = items.get(position);
        holder.binding.tvArchivedName.setText(trip.getName());
        holder.binding.tvArchivedSpent.setText(MoneyUtils.format(trip.getSpentPaise()));

        String status = trip.isCompleted() ? "Completed" : "Active";
        holder.binding.tvArchivedMeta.setText(
                DateUtils.formatDateRange(trip.getStartDate(), trip.getEndDate()) + " · " + status);

        holder.binding.btnRestore.setOnClickListener(v -> {
            if (listener != null) listener.onRestore(trip);
        });
        holder.binding.btnDeleteForever.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(trip);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemArchivedTripBinding binding;
        ViewHolder(ItemArchivedTripBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}