package com.travelbudget.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.databinding.ItemTripBinding;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TravelBudget - RecyclerView Adapter for Trip Cards
 * @author Yash Parmar
 */
public class TripAdapter extends RecyclerView.Adapter<TripAdapter.TripViewHolder> {

    public interface OnTripListener {
        void onTripClick(Trip trip);
        void onTripLongClick(Trip trip);
    }

    private final List<Trip> trips = new ArrayList<>();
    private final Set<Long> selectedIds = new HashSet<>();
    private final OnTripListener listener;

    public TripAdapter(OnTripListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Trip> newList) {
        trips.clear();
        if (newList != null) {
            trips.addAll(newList);
        }
        notifyDataSetChanged();
    }

    public void setSelectedIds(Set<Long> ids) {
        selectedIds.clear();
        if (ids != null) {
            selectedIds.addAll(ids);
        }
        notifyDataSetChanged();
    }

    public Trip getItemAt(int position) {
        return trips.get(position);
    }

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTripBinding binding = ItemTripBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TripViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        Trip trip = trips.get(position);
        Context ctx = holder.itemView.getContext();

        holder.binding.tvTripName.setText(trip.getName());

        String typeText = trip.isGroup() ? "Group" : "Personal";
        String statusText = trip.isCompleted() ? "Completed" : "Active";
        holder.binding.tvTripTag.setText(typeText + " · " + statusText);

        if (trip.isCompleted()) {
            holder.binding.tvTripTag.setTextColor(ContextCompat.getColor(ctx, R.color.success));
        } else {
            holder.binding.tvTripTag.setTextColor(ContextCompat.getColor(ctx, R.color.accent));
        }

        StringBuilder meta = new StringBuilder();
        meta.append(trip.getDestination())
                .append(" · ")
                .append(DateUtils.formatDateRange(trip.getStartDate(), trip.getEndDate()));
        if (trip.isGroup() && trip.getMemberCount() > 0) {
            meta.append(" · ").append(trip.getMemberCount()).append(" members");
        }
        holder.binding.tvTripMeta.setText(meta.toString());

        long spent = trip.getSpentPaise();
        long budget = trip.getEffectiveTotalBudgetPaise();
        int percent = trip.getBudgetUsedPercent();

        holder.binding.tvSpentVsBudget.setText(
                MoneyUtils.format(spent) + " / " + MoneyUtils.format(budget));
        holder.binding.tvPercentUsed.setText(percent + "% used");

        holder.binding.progressBudget.setProgress(Math.min(100, Math.max(0, percent)));
        int barColor;
        if (percent >= 100) {
            barColor = ContextCompat.getColor(ctx, R.color.danger);
        } else if (percent >= trip.getWarnPercent()) {
            barColor = ContextCompat.getColor(ctx, R.color.warning_light);
        } else {
            barColor = ContextCompat.getColor(ctx, R.color.primary);
        }
        holder.binding.progressBudget.setIndicatorColor(barColor);

        boolean isSelected = selectedIds.contains(trip.getId());
        holder.binding.cardTrip.setStrokeColor(ContextCompat.getColor(
                ctx, isSelected ? R.color.accent : R.color.card_border));
        holder.binding.cardTrip.setStrokeWidth(
                isSelected ? dpToPx(ctx, 2) : dpToPx(ctx, 1));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTripClick(trip);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onTripLongClick(trip);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return trips.size();
    }

    private int dpToPx(Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    static class TripViewHolder extends RecyclerView.ViewHolder {
        final ItemTripBinding binding;

        TripViewHolder(ItemTripBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}