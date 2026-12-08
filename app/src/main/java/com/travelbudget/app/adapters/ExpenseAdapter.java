package com.travelbudget.app.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.databinding.ItemExpenseBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - RecyclerView Adapter for Expense Rows
 * @author Yash Parmar
 */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
    }

    private final List<Expense> items = new ArrayList<>();
    private final OnExpenseClickListener listener;

    public ExpenseAdapter(OnExpenseClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Expense> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    public Expense getItemAt(int position) {
        return items.get(position);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExpenseBinding binding = ItemExpenseBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Expense e = items.get(position);
        holder.binding.tvExpenseCategory.setText(e.getCategoryName());
        holder.binding.tvExpenseAmount.setText(MoneyUtils.format(e.getAmountPaise()));

        StringBuilder meta = new StringBuilder();
        if (e.getPayerName() != null && !e.getPayerName().isEmpty()) {
            meta.append(e.getPayerName()).append(" · ");
        }
        meta.append(DateUtils.formatShortDate(e.getDateTime()))
                .append(" · ")
                .append(e.getPaymentMethod());
        if (e.getPlace() != null && !e.getPlace().trim().isEmpty()) {
            meta.append(" · ").append(e.getPlace().trim());
        }
        holder.binding.tvExpenseMeta.setText(meta.toString());

        try {
            holder.binding.cardCatIcon.setCardBackgroundColor(Color.parseColor(e.getCategoryColor()));
        } catch (Exception ignored) {
        }
        holder.binding.ivCatIcon.setImageResource(getIconRes(e.getCategoryIcon()));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onExpenseClick(e);
        });
    }

    public static int getIconRes(String iconKey) {
        if (iconKey == null) return R.drawable.ic_tag;
        switch (iconKey) {
            case "coffee":
                return R.drawable.ic_food;
            case "hotel":
                return R.drawable.ic_home;
            case "ticket":
                return R.drawable.ic_doc;
            case "car":
            case "toll":
            case "fuel":
                return R.drawable.ic_trips;
            case "bag":
                return R.drawable.ic_wallet;
            default:
                return R.drawable.ic_tag;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemExpenseBinding binding;
        ViewHolder(ItemExpenseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}