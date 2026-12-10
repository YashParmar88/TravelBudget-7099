package com.travelbudget.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.databinding.ItemMemberSummaryBinding;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Group Members Summary Adapter
 * @author Yash Parmar
 */
public class MemberSummaryAdapter extends RecyclerView.Adapter<MemberSummaryAdapter.ViewHolder> {

    public interface OnMemberClickListener {
        void onMemberClick(Member member);
    }

    private final List<Member> members = new ArrayList<>();
    private final OnMemberClickListener listener;

    public MemberSummaryAdapter(OnMemberClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Member> list) {
        members.clear();
        if (list != null) members.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemberSummaryBinding binding = ItemMemberSummaryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Member m = members.get(position);
        Context ctx = holder.itemView.getContext();

        holder.binding.tvAvatar.setText(m.getInitial());
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        try {
            circle.setColor(Color.parseColor(m.getColor()));
        } catch (Exception e) {
            circle.setColor(ContextCompat.getColor(ctx, R.color.primary));
        }
        holder.binding.tvAvatar.setBackground(circle);

        holder.binding.tvMemberName.setText(m.getName());
        holder.binding.tvMemberPaidShare.setText(
                "Paid " + MoneyUtils.format(m.getPaidPaise())
                        + " · Share " + MoneyUtils.format(m.getSharePaise()));

        long net = m.getNetPaise();
        holder.binding.tvMemberNet.setText(MoneyUtils.formatSigned(net));
        int netColor = net > 0
                ? ContextCompat.getColor(ctx, R.color.success)
                : (net < 0
                   ? ContextCompat.getColor(ctx, R.color.danger)
                   : ContextCompat.getColor(ctx, R.color.text_muted));
        holder.binding.tvMemberNet.setTextColor(netColor);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onMemberClick(m);
        });
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMemberSummaryBinding binding;
        ViewHolder(ItemMemberSummaryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}