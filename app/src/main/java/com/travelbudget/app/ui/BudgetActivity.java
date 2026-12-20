package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityBudgetBinding;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Budget Tracking, Alerts & Edit Budgets Sheet
 * @author Yash Parmar
 */
public class BudgetActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";

    private ActivityBudgetBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;
    private long tripId;
    private Trip trip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityBudgetBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootBudget, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        expenseDao = new ExpenseDao(this);
        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        if (tripId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnEditBudgets.setOnClickListener(v -> {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(this, "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                return;
            }
            showEditBudgetsSheet();
        });

        loadBudget();
    }

    private void loadBudget() {
        trip = tripDao.getTripById(tripId);
        if (trip == null) {
            finish();
            return;
        }

        long totalBudget = trip.getEffectiveTotalBudgetPaise();
        long spent = trip.getSpentPaise();
        long remaining = totalBudget - spent;
        int pct = trip.getBudgetUsedPercent();

        int ringColor = pct >= 100
                ? ContextCompat.getColor(this, R.color.danger)
                : (pct >= trip.getWarnPercent()
                   ? ContextCompat.getColor(this, R.color.warning)
                   : ContextCompat.getColor(this, R.color.primary));
        binding.budgetDonut.setProgress(pct, ringColor);

        binding.tvBudgetTotal.setText(MoneyUtils.format(totalBudget));
        binding.tvBudgetSpent.setText(MoneyUtils.format(spent));

        if (remaining >= 0) {
            binding.tvBudgetLeftLabel.setText("Left");
            binding.tvBudgetLeft.setText(MoneyUtils.format(remaining));
            binding.tvBudgetLeft.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        } else {
            binding.tvBudgetLeftLabel.setText("Over");
            binding.tvBudgetLeft.setText(MoneyUtils.format(Math.abs(remaining)));
            binding.tvBudgetLeft.setTextColor(ContextCompat.getColor(this, R.color.danger));
        }

        // Projection & Warning Banner
        int duration = Math.max(1, trip.getDurationDays());
        int daysPassed = trip.isCompleted() ? duration
                : Math.max(1, Math.min(duration,
                DateUtils.getDayNumber(trip.getStartDate(), System.currentTimeMillis())));
        long dailyAvg = spent / daysPassed;
        long projected = dailyAvg * duration;
        long warnAmount = (totalBudget * trip.getWarnPercent()) / 100L;

        if (spent >= totalBudget) {
            binding.tvBudgetBanner.setText("100% budget exceeded! Projected total: " + MoneyUtils.format(projected));
            binding.tvBudgetBanner.setTextColor(ContextCompat.getColor(this, R.color.danger));
        } else if (spent >= warnAmount) {
            binding.tvBudgetBanner.setText(trip.getWarnPercent() + "% alert crossed ("
                    + MoneyUtils.format(warnAmount) + "). Estimated final cost: " + MoneyUtils.format(projected));
            binding.tvBudgetBanner.setTextColor(ContextCompat.getColor(this, R.color.warning_light));
        } else if (dailyAvg > 0 && projected > warnAmount) {
            int crossDay = Math.min(duration, Math.max(1, (int) Math.ceil((double) warnAmount / dailyAvg)));
            binding.tvBudgetBanner.setText(trip.getWarnPercent() + "% alert at " + MoneyUtils.format(warnAmount)
                    + ". On track to cross it by Day " + crossDay + ".");
            binding.tvBudgetBanner.setTextColor(ContextCompat.getColor(this, R.color.warning_light));
        } else {
            binding.tvBudgetBanner.setText("Safe pace! Projected total: " + MoneyUtils.format(projected)
                    + " (" + MoneyUtils.format(dailyAvg) + "/day)");
            binding.tvBudgetBanner.setTextColor(ContextCompat.getColor(this, R.color.success));
        }

        // Per-member budget bars
        if (trip.isGroup()) {
            binding.cardPerMemberBudget.setVisibility(View.VISIBLE);
            binding.layoutMemberBudgets.removeAllViews();
            List<Member> members = expenseDao.getMemberSummariesForTrip(tripId);
            long perMemberTarget = Math.max(1L, trip.getPerMemberBudgetPaise());

            for (Member m : members) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, dp(4), 0, dp(4));

                TextView tvName = new TextView(this);
                tvName.setText(m.getName());
                tvName.setTextSize(14f);
                tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                long mSpent = m.getSharePaise();
                TextView tvAmt = new TextView(this);
                tvAmt.setText(MoneyUtils.format(mSpent) + " / " + MoneyUtils.format(perMemberTarget));
                tvAmt.setTextSize(13f);
                tvAmt.setTextColor(ContextCompat.getColor(this,
                        mSpent > perMemberTarget ? R.color.danger : R.color.text_muted));

                row.addView(tvName);
                row.addView(tvAmt);

                LinearProgressIndicator bar = new LinearProgressIndicator(this);
                bar.setMax(100);
                int mPct = (int) Math.min(100, Math.round((mSpent * 100.0) / perMemberTarget));
                bar.setProgress(mPct);
                bar.setTrackColor(ContextCompat.getColor(this, R.color.surface_input));
                bar.setIndicatorColor(ContextCompat.getColor(this,
                        mSpent > perMemberTarget ? R.color.danger : R.color.primary));
                bar.setTrackCornerRadius(dp(4));
                bar.setTrackThickness(dp(6));
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                bLp.bottomMargin = dp(10);
                bar.setLayoutParams(bLp);

                binding.layoutMemberBudgets.addView(row);
                binding.layoutMemberBudgets.addView(bar);
            }
        } else {
            binding.cardPerMemberBudget.setVisibility(View.GONE);
        }
    }

    private void showEditBudgetsSheet() {
        if (trip == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView title = new TextView(this);
        title.setText("Edit budgets");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        root.addView(title);

        int memberCount = trip.isGroup() ? Math.max(1, trip.getMemberCount()) : 1;
        final String[] mode = {trip.getBudgetType()};
        final int[] warnPct = {trip.getWarnPercent()};
        final boolean[] updating = {false};

        LinearLayout inputsRow = new LinearLayout(this);
        inputsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams irLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        irLp.topMargin = dp(14);
        inputsRow.setLayoutParams(irLp);

        EditText etTotal = new EditText(this);
        etTotal.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etTotal.setBackgroundResource(R.drawable.bg_input);
        etTotal.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        etTotal.setPadding(dp(12), dp(10), dp(12), dp(10));
        etTotal.setText(MoneyUtils.paiseToInputString(trip.getEffectiveTotalBudgetPaise()));

        LinearLayout col1 = new LinearLayout(this);
        col1.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams c1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c1Lp.setMarginEnd(dp(6));
        col1.setLayoutParams(c1Lp);
        TextView lbl1 = new TextView(this);
        lbl1.setText("TOTAL TRIP (₹)");
        lbl1.setTextSize(11f);
        lbl1.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        lbl1.setPadding(0, 0, 0, dp(6));
        col1.addView(lbl1);
        col1.addView(etTotal);
        inputsRow.addView(col1);

        EditText etPerMember = new EditText(this);
        if (trip.isGroup()) {
            etPerMember.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            etPerMember.setBackgroundResource(R.drawable.bg_input);
            etPerMember.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            etPerMember.setPadding(dp(12), dp(10), dp(12), dp(10));
            etPerMember.setText(MoneyUtils.paiseToInputString(trip.getPerMemberBudgetPaise()));

            LinearLayout col2 = new LinearLayout(this);
            col2.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams c2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            c2Lp.setMarginStart(dp(6));
            col2.setLayoutParams(c2Lp);
            TextView lbl2 = new TextView(this);
            lbl2.setText("PER MEMBER (₹)");
            lbl2.setTextSize(11f);
            lbl2.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            lbl2.setPadding(0, 0, 0, dp(6));
            col2.addView(lbl2);
            col2.addView(etPerMember);
            inputsRow.addView(col2);

            etTotal.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (updating[0]) return;
                    updating[0] = true;
                    mode[0] = Trip.BUDGET_TOTAL;
                    long t = MoneyUtils.parseToPaise(s.toString());
                    if (t > 0) etPerMember.setText(MoneyUtils.paiseToInputString(t / memberCount));
                    updating[0] = false;
                }
                @Override public void afterTextChanged(Editable s) {}
            });

            etPerMember.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (updating[0]) return;
                    updating[0] = true;
                    mode[0] = Trip.BUDGET_PER_PERSON;
                    long p = MoneyUtils.parseToPaise(s.toString());
                    if (p > 0) etTotal.setText(MoneyUtils.paiseToInputString(p * memberCount));
                    updating[0] = false;
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }
        root.addView(inputsRow);

        TextView warnLbl = new TextView(this);
        warnLbl.setText("WARN ME AT");
        warnLbl.setTextSize(11f);
        warnLbl.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        warnLbl.setPadding(0, dp(14), 0, dp(6));
        root.addView(warnLbl);

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(chipRow);

        int[] pcts = {70, 80, 90};
        Runnable[] renderPcts = new Runnable[1];
        renderPcts[0] = () -> {
            chipRow.removeAllViews();
            for (int p : pcts) {
                boolean sel = warnPct[0] == p;
                TextView chip = new TextView(this);
                chip.setText(p + "%");
                chip.setTextSize(13f);
                chip.setGravity(Gravity.CENTER);
                chip.setBackgroundResource(R.drawable.bg_chip_selector);
                chip.setSelected(sel);
                chip.setTextColor(ContextCompat.getColor(this, sel ? R.color.text_on_accent : R.color.text_primary));
                chip.setPadding(dp(18), 0, dp(18), 0);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
                clp.setMarginEnd(dp(8));
                chip.setLayoutParams(clp);
                chip.setOnClickListener(v -> {
                    warnPct[0] = p;
                    renderPcts[0].run();
                });
                chipRow.addView(chip);
            }
        };
        renderPcts[0].run();

        SwitchMaterial swExceeded = new SwitchMaterial(this);
        swExceeded.setText("Warn when exceeded (100%)");
        swExceeded.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        swExceeded.setChecked(trip.isWarnExceeded());
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.topMargin = dp(10);
        swExceeded.setLayoutParams(swLp);
        root.addView(swExceeded);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = dp(16);
        btnRow.setLayoutParams(brLp);

        MaterialButton btnCancel = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        btnCancel.setCornerRadius(dp(14));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        clp.setMarginEnd(dp(8));
        btnCancel.setLayoutParams(clp);
        btnCancel.setOnClickListener(v -> sheet.dismiss());
        btnRow.addView(btnCancel);

        MaterialButton btnSave = new MaterialButton(this);
        btnSave.setText("Save");
        btnSave.setTextColor(ContextCompat.getColor(this, R.color.white));
        btnSave.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary));
        btnSave.setCornerRadius(dp(14));
        btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        btnSave.setOnClickListener(v -> {
            long saveAmt = Trip.BUDGET_PER_PERSON.equals(mode[0]) && trip.isGroup()
                    ? MoneyUtils.parseToPaise(etPerMember.getText().toString())
                    : MoneyUtils.parseToPaise(etTotal.getText().toString());
            if (saveAmt <= 0) {
                etTotal.setError("Budget must be > ₹0");
                return;
            }
            tripDao.updateTripBudget(tripId, mode[0], saveAmt, warnPct[0], swExceeded.isChecked());
            Toast.makeText(this, "Budget updated", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
            loadBudget();
        });
        btnRow.addView(btnSave);

        root.addView(btnRow);
        sheet.setContentView(root);
        sheet.show();
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}