package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.databinding.ActivitySettlementHistoryBinding;
import com.travelbudget.app.databinding.ItemSettlementHistoryBinding;
import com.travelbudget.app.model.SettlementItem;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Settlement History (All / Settled / Pending + Undo)
 * @author Yash Parmar
 */
public class SettlementHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";

    private static final int TAB_ALL = 0;
    private static final int TAB_SETTLED = 1;
    private static final int TAB_PENDING = 2;

    private ActivitySettlementHistoryBinding binding;
    private SettlementDao settlementDao;
    private HistoryAdapter adapter;
    private long tripId;
    private int activeTab = TAB_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivitySettlementHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootHistory, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        settlementDao = new SettlementDao(this);
        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        if (tripId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        adapter = new HistoryAdapter();
        binding.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.rvHistory.setAdapter(adapter);

        binding.chipHistAll.setOnClickListener(v -> { activeTab = TAB_ALL; loadHistory(); });
        binding.chipHistSettled.setOnClickListener(v -> { activeTab = TAB_SETTLED; loadHistory(); });
        binding.chipHistPending.setOnClickListener(v -> { activeTab = TAB_PENDING; loadHistory(); });

        loadHistory();
    }

    private void loadHistory() {
        styleChip(binding.chipHistAll, activeTab == TAB_ALL);
        styleChip(binding.chipHistSettled, activeTab == TAB_SETTLED);
        styleChip(binding.chipHistPending, activeTab == TAB_PENDING);

        List<SettlementItem> list = new ArrayList<>();
        if (activeTab == TAB_ALL || activeTab == TAB_SETTLED) {
            list.addAll(settlementDao.getSettledHistory(tripId));
        }
        if (activeTab == TAB_ALL || activeTab == TAB_PENDING) {
            list.addAll(settlementDao.getPendingTransfers(tripId));
        }

        if (list.isEmpty()) {
            binding.tvHistoryEmpty.setVisibility(View.VISIBLE);
            binding.rvHistory.setVisibility(View.GONE);
        } else {
            binding.tvHistoryEmpty.setVisibility(View.GONE);
            binding.rvHistory.setVisibility(View.VISIBLE);
            adapter.submitList(list);
        }
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {
        private final List<SettlementItem> items = new ArrayList<>();

        void submitList(List<SettlementItem> newList) {
            items.clear();
            items.addAll(newList);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemSettlementHistoryBinding b = ItemSettlementHistoryBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new VH(b);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            SettlementItem item = items.get(pos);
            boolean isSettled = "settled".equals(item.getStatus());

            h.b.tvHistNames.setText(item.getFromName() + " → " + item.getToName());
            h.b.tvHistAmount.setText(MoneyUtils.format(item.getAmountPaise()));

            if (isSettled) {
                h.b.cardHistBadge.setCardBackgroundColor(
                        ContextCompat.getColor(SettlementHistoryActivity.this, R.color.success_dark));
                h.b.tvHistBadgeIcon.setText("✓");
                h.b.tvHistMeta.setText(DateUtils.formatShortDate(item.getPaidDate()) + " · " + item.getMethod());
                h.b.btnHistUndo.setVisibility(View.VISIBLE);
                h.b.btnHistUndo.setOnClickListener(v -> new AlertDialog.Builder(SettlementHistoryActivity.this)
                        .setTitle("Undo settled payment?")
                        .setMessage("Remove " + MoneyUtils.format(item.getAmountPaise())
                                + " payment from " + item.getFromName() + " to " + item.getToName() + "?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Undo", (d, w) -> {
                            settlementDao.undoSettledPayment(item.getId());
                            Toast.makeText(SettlementHistoryActivity.this, "Payment undone", Toast.LENGTH_SHORT).show();
                            loadHistory();
                        })
                        .show());
            } else {
                h.b.cardHistBadge.setCardBackgroundColor(
                        ContextCompat.getColor(SettlementHistoryActivity.this, R.color.warning));
                h.b.tvHistBadgeIcon.setText("•");
                h.b.tvHistMeta.setText("Pending");
                h.b.btnHistUndo.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemSettlementHistoryBinding b;
            VH(ItemSettlementHistoryBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }
}