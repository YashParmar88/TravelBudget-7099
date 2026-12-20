package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.R;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.ReceiptDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityExpenseDetailBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.io.File;
import java.util.List;

/**
 * TravelBudget - Expense Detail Screen (View, Bill Thumbnail, Shares, Edit, Delete, Flag/Review)
 * @author Yash Parmar
 */
public class ExpenseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    private ActivityExpenseDetailBinding binding;
    private ExpenseDao expenseDao;
    private ReceiptDao receiptDao;
    private TripDao tripDao;
    private long expenseId;
    private Expense expense;
    private Trip trip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityExpenseDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootExpenseDetail, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        expenseDao = new ExpenseDao(this);
        receiptDao = new ReceiptDao(this);
        tripDao = new TripDao(this);
        expenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1L);
        if (expenseId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        View.OnClickListener openEdit = v -> {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(this, "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, AddEditExpenseActivity.class);
            intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, expense.getTripId());
            intent.putExtra(AddEditExpenseActivity.EXTRA_EXPENSE_ID, expenseId);
            startActivity(intent);
        };
        binding.btnEditTop.setOnClickListener(openEdit);
        binding.btnDetailEdit.setOnClickListener(openEdit);

        binding.btnDetailDelete.setOnClickListener(v -> {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(this, "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle("Delete this expense?")
                    .setMessage("Shares and settlement will be recalculated.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        receiptDao.removeReceipt(expenseId);
                        expenseDao.deleteExpense(expenseId);
                        Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .show();
        });

        binding.btnDetailFlag.setOnClickListener(v -> {
            expenseDao.updateReviewStatus(expenseId, Expense.REVIEW_FLAGGED);
            loadDetail();
        });

        binding.btnDetailReviewed.setOnClickListener(v -> {
            expenseDao.updateReviewStatus(expenseId, Expense.REVIEW_REVIEWED);
            loadDetail();
        });

        binding.cardDetailBill.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReceiptViewerActivity.class);
            intent.putExtra(ReceiptViewerActivity.EXTRA_EXPENSE_ID, expenseId);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDetail();
    }

    private void loadDetail() {
        expense = expenseDao.getExpenseById(expenseId);
        if (expense == null) {
            finish();
            return;
        }
        trip = tripDao.getTripById(expense.getTripId());

        String title = expense.getCategoryName();
        if (expense.getPlace() != null && !expense.getPlace().trim().isEmpty()) {
            title = title + " · " + expense.getPlace().trim();
        }
        binding.tvDetailTitle.setText(title);
        binding.tvDetailAmount.setText(MoneyUtils.format(expense.getAmountPaise()));
        binding.tvDetailDateTime.setText(DateUtils.formatDateTime(expense.getDateTime()));

        String status = expense.getReviewStatus();
        if (Expense.REVIEW_REVIEWED.equals(status)) {
            binding.tvReviewBadge.setText("Reviewed");
            binding.tvReviewBadge.setTextColor(ContextCompat.getColor(this, R.color.success));
        } else if (Expense.REVIEW_FLAGGED.equals(status)) {
            binding.tvReviewBadge.setText("Flagged");
            binding.tvReviewBadge.setTextColor(ContextCompat.getColor(this, R.color.danger));
        } else {
            binding.tvReviewBadge.setText("Pending review");
            binding.tvReviewBadge.setTextColor(ContextCompat.getColor(this, R.color.warning_light));
        }

        // Bill Photo Thumbnail
        String path = expense.getReceiptPath();
        if (path != null && new File(path).exists()) {
            binding.cardDetailBill.setVisibility(View.VISIBLE);
            binding.tvDetailBillFile.setText(new File(path).getName() + " · Tap to zoom");
            Bitmap thumb = BitmapFactory.decodeFile(path);
            if (thumb != null) {
                binding.ivDetailBillThumb.setImageBitmap(thumb);
            }
        } else {
            binding.cardDetailBill.setVisibility(View.GONE);
        }

        if (trip != null && trip.isGroup()) {
            binding.rowPaidBy.setVisibility(View.VISIBLE);
            binding.rowSplit.setVisibility(View.VISIBLE);
            binding.tvDetailPaidBy.setText(expense.getPayerName() != null ? expense.getPayerName() : "—");
            String splitLbl = Expense.SPLIT_PERSONAL.equals(expense.getSplitType())
                    ? "Personal"
                    : (Expense.SPLIT_CUSTOM.equals(expense.getSplitType()) ? "Custom" : "Equal")
                      + " · " + expense.getParticipantCount() + " people";
            binding.tvDetailSplit.setText(splitLbl);

            List<ExpenseDao.ParticipantShare> shares = expenseDao.getParticipantShares(expenseId);
            if (!shares.isEmpty()) {
                binding.cardDetailShares.setVisibility(View.VISIBLE);
                binding.layoutDetailShares.removeAllViews();
                for (ExpenseDao.ParticipantShare ps : shares) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setPadding(0, dp(4), 0, dp(4));

                    TextView tvName = new TextView(this);
                    tvName.setText(ps.memberName);
                    tvName.setTextSize(14f);
                    tvName.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
                    tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView tvShare = new TextView(this);
                    tvShare.setText(MoneyUtils.format(ps.sharePaise));
                    tvShare.setTextSize(14f);
                    tvShare.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvShare.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

                    row.addView(tvName);
                    row.addView(tvShare);
                    binding.layoutDetailShares.addView(row);
                }
            } else {
                binding.cardDetailShares.setVisibility(View.GONE);
            }
        } else {
            binding.rowPaidBy.setVisibility(View.GONE);
            binding.rowSplit.setVisibility(View.GONE);
            binding.cardDetailShares.setVisibility(View.GONE);
        }

        binding.tvDetailPayment.setText(expense.getPaymentMethod());
        String notes = expense.getNotes();
        binding.tvDetailNotes.setText((notes != null && !notes.trim().isEmpty()) ? notes.trim() : "—");
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}