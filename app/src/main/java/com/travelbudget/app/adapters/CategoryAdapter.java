package com.travelbudget.app.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.databinding.ItemCategoryBinding;
import com.travelbudget.app.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Categories List Adapter
 * @author Yash Parmar
 */
public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public interface OnCategoryEditListener {
        void onEditCategory(Category category);
    }

    private final List<Category> items = new ArrayList<>();
    private final OnCategoryEditListener listener;

    public CategoryAdapter(OnCategoryEditListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Category> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category c = items.get(position);
        holder.binding.tvCatName.setText(c.getName());

        String typeLabel = c.isDefault() ? "Default" : "Custom";
        String sub = c.getExpenseCount() > 0
                ? typeLabel + " · " + c.getExpenseCount() + " expenses"
                : typeLabel;
        holder.binding.tvCatSubtitle.setText(sub);

        try {
            holder.binding.cardCatColor.setCardBackgroundColor(Color.parseColor(c.getColor()));
        } catch (Exception ignored) {
        }
        holder.binding.ivCatIcon.setImageResource(ExpenseAdapter.getIconRes(c.getIcon()));

        if (c.isDefault()) {
            holder.binding.btnEditCategory.setVisibility(View.GONE);
        } else {
            holder.binding.btnEditCategory.setVisibility(View.VISIBLE);
            holder.binding.btnEditCategory.setOnClickListener(v -> {
                if (listener != null) listener.onEditCategory(c);
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemCategoryBinding binding;
        ViewHolder(ItemCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}