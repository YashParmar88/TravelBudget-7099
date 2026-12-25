package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.data.db.ReportDao;
import com.travelbudget.app.databinding.ActivityReportsBinding;
import com.travelbudget.app.databinding.ItemReportHistoryBinding;
import com.travelbudget.app.model.ReportItem;
import com.travelbudget.app.utils.MoneyUtils;
import com.travelbudget.app.utils.PdfReportGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Previous Generated PDF Reports History (View / Share / Delete)
 * @author Yash Parmar
 */
public class ReportsActivity extends AppCompatActivity {

    private ActivityReportsBinding binding;
    private ReportDao reportDao;
    private ReportAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityReportsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootReports, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        reportDao = new ReportDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new ReportAdapter();
        binding.rvReports.setLayoutManager(new LinearLayoutManager(this));
        binding.rvReports.setAdapter(adapter);
        loadReports();
    }

    private void loadReports() {
        List<ReportItem> list = reportDao.getAllReports();
        if (list.isEmpty()) {
            binding.cardReportsEmpty.setVisibility(View.VISIBLE);
            binding.rvReports.setVisibility(View.GONE);
        } else {
            binding.cardReportsEmpty.setVisibility(View.GONE);
            binding.rvReports.setVisibility(View.VISIBLE);
            adapter.submitList(list);
        }
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    private class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.VH> {
        private final List<ReportItem> items = new ArrayList<>();

        void submitList(List<ReportItem> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemReportHistoryBinding b = ItemReportHistoryBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new VH(b);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            ReportItem r = items.get(pos);
            h.b.tvRepTripName.setText(r.getTripName());
            h.b.tvRepAmount.setText(MoneyUtils.format(r.getTotalAmountPaise()));
            h.b.tvRepMeta.setText(r.getDateRangeText() + " · PDF");

            h.b.btnRepView.setOnClickListener(v ->
                    PdfReportGenerator.openPdf(ReportsActivity.this, r.getFilePath()));
            h.b.btnRepShare.setOnClickListener(v ->
                    PdfReportGenerator.sharePdf(ReportsActivity.this, r.getFilePath(), false));
            h.b.btnRepDelete.setOnClickListener(v -> new AlertDialog.Builder(ReportsActivity.this)
                    .setTitle("Delete this report?")
                    .setMessage("Remove \"" + r.getFileName() + "\"?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        reportDao.deleteReport(r.getId(), r.getFilePath());
                        Toast.makeText(ReportsActivity.this, "Report deleted", Toast.LENGTH_SHORT).show();
                        loadReports();
                    })
                    .show());
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemReportHistoryBinding b;
            VH(ItemReportHistoryBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }
}