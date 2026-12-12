package com.travelbudget.app.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.databinding.ItemSettlementPendingBinding;
import com.travelbudget.app.model.SettlementItem;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Adapter for Greedy Pending Settlement Cards
 * @author Yash Parmar
 */
public class PendingSettlementAdapter extends RecyclerView.Adapter<PendingSettlementAdapter.ViewHolder> {

    public interface OnSettlementActionListener {
        void onPartialClick(SettlementItem item);
        void onMarkSettledClick(SettlementItem item);
    }

    private final List<SettlementItem> items = new ArrayList<>();
    private final OnSettlementActionListener listener;

    public PendingSettlementAdapter(OnSettlementActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<SettlementItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSettlementPendingBinding binding = ItemSettlementPendingBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SettlementItem item = items.get(position);
        holder.binding.tvWhoOwesWhom.setText(item.getFromName() + " → " + item.getToName());
        holder.binding.tvTransferAmount.setText(MoneyUtils.format(item.getAmountPaise()));

        holder.binding.btnPartial.setOnClickListener(v -> {
            if (listener != null) listener.onPartialClick(item);
        });
        holder.binding.btnMarkSettled.setOnClickListener(v -> {
            if (listener != null) listener.onMarkSettledClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemSettlementPendingBinding binding;
        ViewHolder(ItemSettlementPendingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}