package com.travelbudget.app.ui;

import android.content.Intent;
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
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityExpenseReviewBinding;
import com.travelbudget.app.databinding.ItemExpenseReviewBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Expense Review Screen (All / Pending / Reviewed / Flagged)
 * @author Yash Parmar
 */
public class ExpenseReviewActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";
    public static final String EXTRA_INITIAL_FILTER = "extra_initial_filter";

    private static final int TAB_ALL = 0;
    private static final int TAB_PENDING = 1;
    private static final int TAB_REVIEWED = 2;
    private static final int TAB_FLAGGED = 3;

    private ActivityExpenseReviewBinding binding;
    private ExpenseDao expenseDao;
    private TripDao tripDao;
    private ReviewAdapter adapter;
    private long tripId;
    private Trip trip;
    private int activeTab = TAB_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityExpenseReviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootExpenseReview, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        expenseDao = new ExpenseDao(this);
        tripDao = new TripDao(this);

        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        if (tripId <= 0) {
            finish();
            return;
        }
        String initFilter = getIntent().getStringExtra(EXTRA_INITIAL_FILTER);
        if (Expense.REVIEW_FLAGGED.equals(initFilter)) activeTab = TAB_FLAGGED;
        else if (Expense.REVIEW_PENDING.equals(initFilter)) activeTab = TAB_PENDING;

        binding.btnBack.setOnClickListener(v -> finish());
        adapter = new ReviewAdapter();
        binding.rvExpenseReview.setLayoutManager(new LinearLayoutManager(this));
        binding.rvExpenseReview.setAdapter(adapter);

        binding.chipRevAll.setOnClickListener(v -> { activeTab = TAB_ALL; loadList(); });
        binding.chipRevPending.setOnClickListener(v -> { activeTab = TAB_PENDING; loadList(); });
        binding.chipRevReviewed.setOnClickListener(v -> { activeTab = TAB_REVIEWED; loadList(); });
        binding.chipRevFlagged.setOnClickListener(v -> { activeTab = TAB_FLAGGED; loadList(); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadList();
    }

    private void loadList() {
        trip = tripDao.getTripById(tripId);
        styleChip(binding.chipRevAll, activeTab == TAB_ALL);
        styleChip(binding.chipRevPending, activeTab == TAB_PENDING);
        styleChip(binding.chipRevReviewed, activeTab == TAB_REVIEWED);
        styleChip(binding.chipRevFlagged, activeTab == TAB_FLAGGED);

        List<Expense> all = expenseDao.getExpensesForTrip(tripId);
        List<Expense> filtered = new ArrayList<>();
        for (Expense e : all) {
            String st = e.getReviewStatus();
            if (activeTab == TAB_PENDING && !Expense.REVIEW_PENDING.equals(st)) continue;
            if (activeTab == TAB_REVIEWED && !Expense.REVIEW_REVIEWED.equals(st)) continue;
            if (activeTab == TAB_FLAGGED && !Expense.REVIEW_FLAGGED.equals(st)) continue;
            filtered.add(e);
        }

        if (filtered.isEmpty()) {
            binding.tvRevEmpty.setVisibility(View.VISIBLE);
            binding.rvExpenseReview.setVisibility(View.GONE);
        } else {
            binding.tvRevEmpty.setVisibility(View.GONE);
            binding.rvExpenseReview.setVisibility(View.VISIBLE);
            adapter.submitList(filtered);
        }
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(
                this, selected ? R.color.text_on_accent : R.color.text_primary));
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    private class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.VH> {
        private final List<Expense> items = new ArrayList<>();

        void submitList(List<Expense> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemExpenseReviewBinding b = ItemExpenseReviewBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new VH(b);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Expense e = items.get(pos);
            String cat = e.getCategoryName().split(" ")[0];
            h.b.tvRevTitle.setText(cat + " " + MoneyUtils.format(e.getAmountPaise()));

            String meta = (e.getPayerName() != null && !e.getPayerName().isEmpty() ? e.getPayerName() + " · " : "")
                    + DateUtils.formatShortDate(e.getDateTime());
            if (e.getPlace() != null && !e.getPlace().isEmpty()) meta += " · " + e.getPlace();
            h.b.tvRevMeta.setText(meta);

            String st = e.getReviewStatus();
            if (Expense.REVIEW_FLAGGED.equals(st)) {
                h.b.tvRevStatus.setText("Flagged");
                h.b.tvRevStatus.setTextColor(ContextCompat.getColor(ExpenseReviewActivity.this, R.color.danger));
                h.b.btnRevLeft.setText("Edit");
                h.b.btnRevLeft.setOnClickListener(v -> openEdit(e));
                h.b.btnRevMark.setVisibility(View.VISIBLE);
            } else if (Expense.REVIEW_REVIEWED.equals(st)) {
                h.b.tvRevStatus.setText("Reviewed");
                h.b.tvRevStatus.setTextColor(ContextCompat.getColor(ExpenseReviewActivity.this, R.color.success));
                h.b.btnRevLeft.setText("Flag");
                h.b.btnRevLeft.setOnClickListener(v -> {
                    expenseDao.updateReviewStatus(e.getId(), Expense.REVIEW_FLAGGED);
                    loadList();
                });
                h.b.btnRevMark.setVisibility(View.GONE);
            } else {
                h.b.tvRevStatus.setText("Pending");
                h.b.tvRevStatus.setTextColor(ContextCompat.getColor(ExpenseReviewActivity.this, R.color.warning_light));
                h.b.btnRevLeft.setText("Flag");
                h.b.btnRevLeft.setOnClickListener(v -> {
                    expenseDao.updateReviewStatus(e.getId(), Expense.REVIEW_FLAGGED);
                    loadList();
                });
                h.b.btnRevMark.setVisibility(View.VISIBLE);
            }

            h.b.btnRevMark.setOnClickListener(v -> {
                expenseDao.updateReviewStatus(e.getId(), Expense.REVIEW_REVIEWED);
                loadList();
            });
        }

        private void openEdit(Expense e) {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(ExpenseReviewActivity.this, "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(ExpenseReviewActivity.this, AddEditExpenseActivity.class);
            intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId);
            intent.putExtra(AddEditExpenseActivity.EXTRA_EXPENSE_ID, e.getId());
            startActivity(intent);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemExpenseReviewBinding b;
            VH(ItemExpenseReviewBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }
}