package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityGlobalSearchBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TravelBudget - Global Search across Trips, Expenses, Locations & Receipts
 * @author Yash Parmar
 */
public class GlobalSearchActivity extends AppCompatActivity {

    private static final int MODE_ALL = 0;
    private static final int MODE_TRIPS = 1;
    private static final int MODE_AMOUNT = 2;
    private static final int MODE_DATE = 3;
    private static final int MODE_CATEGORY = 4;
    private static final int MODE_LOCATION = 5;

    private ActivityGlobalSearchBinding binding;
    private List<Trip> allTrips;
    private List<Expense> allExpenses;
    private int activeMode = MODE_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityGlobalSearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootGlobalSearch, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnClearSearch.setOnClickListener(v -> binding.etGlobalQuery.setText(""));

        binding.chipSrcAll.setOnClickListener(v -> { activeMode = MODE_ALL; runSearch(); });
        binding.chipSrcTrips.setOnClickListener(v -> { activeMode = MODE_TRIPS; runSearch(); });
        binding.chipSrcAmount.setOnClickListener(v -> { activeMode = MODE_AMOUNT; runSearch(); });
        binding.chipSrcDate.setOnClickListener(v -> { activeMode = MODE_DATE; runSearch(); });
        binding.chipSrcCategory.setOnClickListener(v -> { activeMode = MODE_CATEGORY; runSearch(); });
        binding.chipSrcLocation.setOnClickListener(v -> { activeMode = MODE_LOCATION; runSearch(); });

        binding.etGlobalQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { runSearch(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        allTrips = new TripDao(this).getAllTrips(false);
        allExpenses = new ExpenseDao(this).getAllExpensesForSearch();
        runSearch();
    }

    private void runSearch() {
        styleChip(binding.chipSrcAll, activeMode == MODE_ALL);
        styleChip(binding.chipSrcTrips, activeMode == MODE_TRIPS);
        styleChip(binding.chipSrcAmount, activeMode == MODE_AMOUNT);
        styleChip(binding.chipSrcDate, activeMode == MODE_DATE);
        styleChip(binding.chipSrcCategory, activeMode == MODE_CATEGORY);
        styleChip(binding.chipSrcLocation, activeMode == MODE_LOCATION);

        String q = binding.etGlobalQuery.getText().toString().trim().toLowerCase(Locale.ENGLISH);
        binding.layoutSearchResults.removeAllViews();

        List<Trip> matchedTrips = new ArrayList<>();
        if (allTrips != null && (activeMode == MODE_ALL || activeMode == MODE_TRIPS || activeMode == MODE_LOCATION)) {
            for (Trip t : allTrips) {
                if (q.isEmpty() || t.getName().toLowerCase(Locale.ENGLISH).contains(q)
                        || t.getDestination().toLowerCase(Locale.ENGLISH).contains(q)) {
                    matchedTrips.add(t);
                }
            }
        }

        List<Expense> matchedExpenses = new ArrayList<>();
        List<Expense> matchedReceipts = new ArrayList<>();
        if (allExpenses != null && activeMode != MODE_TRIPS) {
            for (Expense e : allExpenses) {
                if (matchesExpense(e, q)) {
                    matchedExpenses.add(e);
                    if (e.getReceiptPath() != null && new File(e.getReceiptPath()).exists()) {
                        matchedReceipts.add(e);
                    }
                }
            }
        }

        if (matchedTrips.isEmpty() && matchedExpenses.isEmpty() && matchedReceipts.isEmpty()) {
            binding.cardSearchEmpty.setVisibility(View.VISIBLE);
            binding.scrollSearchResults.setVisibility(View.GONE);
            binding.tvSearchEmptyTitle.setText(q.isEmpty() ? "No data yet" : "No results for \"" + q + "\"");
            return;
        }

        binding.cardSearchEmpty.setVisibility(View.GONE);
        binding.scrollSearchResults.setVisibility(View.VISIBLE);

        if (!matchedTrips.isEmpty()) {
            addSectionLabel("TRIPS (" + matchedTrips.size() + ")");
            LinearLayout card = makeContainerCard();
            for (Trip t : matchedTrips) {
                card.addView(buildTripRow(t));
            }
            binding.layoutSearchResults.addView(card);
        }

        if (!matchedExpenses.isEmpty()) {
            addSectionLabel("EXPENSES (" + matchedExpenses.size() + ")");
            LinearLayout card = makeContainerCard();
            int limit = Math.min(25, matchedExpenses.size());
            for (int i = 0; i < limit; i++) {
                card.addView(buildExpenseRow(matchedExpenses.get(i)));
            }
            binding.layoutSearchResults.addView(card);
        }

        if (!matchedReceipts.isEmpty()) {
            addSectionLabel("RECEIPTS (" + matchedReceipts.size() + ")");
            LinearLayout card = makeContainerCard();
            for (Expense r : matchedReceipts) {
                card.addView(buildReceiptRow(r));
            }
            binding.layoutSearchResults.addView(card);
        }
    }

    private boolean matchesExpense(Expense e, String q) {
        if (q.isEmpty()) return true;
        String amt = MoneyUtils.paiseToInputString(e.getAmountPaise());
        String amtFmt = MoneyUtils.format(e.getAmountPaise()).toLowerCase(Locale.ENGLISH);
        String date = DateUtils.formatDate(e.getDateTime()).toLowerCase(Locale.ENGLISH);
        String cat = e.getCategoryName() != null ? e.getCategoryName().toLowerCase(Locale.ENGLISH) : "";
        String place = e.getPlace() != null ? e.getPlace().toLowerCase(Locale.ENGLISH) : "";
        String notes = e.getNotes() != null ? e.getNotes().toLowerCase(Locale.ENGLISH) : "";
        String tripNm = e.getTripName() != null ? e.getTripName().toLowerCase(Locale.ENGLISH) : "";

        if (activeMode == MODE_AMOUNT) return amt.contains(q) || amtFmt.contains(q);
        if (activeMode == MODE_DATE) return date.contains(q);
        if (activeMode == MODE_CATEGORY) return cat.contains(q);
        if (activeMode == MODE_LOCATION) return place.contains(q) || tripNm.contains(q);
        return amt.contains(q) || amtFmt.contains(q) || date.contains(q)
                || cat.contains(q) || place.contains(q) || notes.contains(q) || tripNm.contains(q);
    }

    private void addSectionLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        tv.setPadding(0, dp(10), 0, dp(6));
        binding.layoutSearchResults.addView(tv);
    }

    private LinearLayout makeContainerCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        return card;
    }

    private View buildTripRow(Trip t) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView t1 = new TextView(this);
        t1.setText(t.getName());
        t1.setTextSize(15f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        t1.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        TextView t2 = new TextView(this);
        t2.setText(t.getDestination() + " · " + DateUtils.formatDateRange(t.getStartDate(), t.getEndDate()));
        t2.setTextSize(12f);
        t2.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        col.addView(t1);
        col.addView(t2);

        TextView amt = new TextView(this);
        amt.setText(MoneyUtils.format(t.getSpentPaise()));
        amt.setTextSize(15f);
        amt.setTypeface(null, android.graphics.Typeface.BOLD);
        amt.setTextColor(ContextCompat.getColor(this, R.color.accent));

        row.addView(col);
        row.addView(amt);
        row.setOnClickListener(v -> {
            Intent intent = new Intent(this, TripDetailsActivity.class);
            intent.putExtra(TripDetailsActivity.EXTRA_TRIP_ID, t.getId());
            startActivity(intent);
        });
        return row;
    }

    private View buildExpenseRow(Expense e) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout iconBox = new LinearLayout(this);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(10));
        try { gd.setColor(Color.parseColor(e.getCategoryColor())); }
        catch (Exception ex) { gd.setColor(ContextCompat.getColor(this, R.color.primary)); }
        iconBox.setBackground(gd);

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
        iv.setImageResource(ExpenseAdapter.getIconRes(e.getCategoryIcon()));
        iv.setColorFilter(ContextCompat.getColor(this, R.color.white));
        iconBox.addView(iv);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.setMarginStart(dp(12));
        col.setLayoutParams(cLp);

        TextView t1 = new TextView(this);
        t1.setText(e.getCategoryName());
        t1.setTextSize(14f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        t1.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        String sub = e.getTripName() + " · " + DateUtils.formatShortDate(e.getDateTime());
        if (e.getPlace() != null && !e.getPlace().isEmpty()) sub += " · " + e.getPlace();
        TextView t2 = new TextView(this);
        t2.setText(sub);
        t2.setTextSize(12f);
        t2.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        col.addView(t1);
        col.addView(t2);

        TextView amt = new TextView(this);
        amt.setText(MoneyUtils.format(e.getAmountPaise()));
        amt.setTextSize(15f);
        amt.setTypeface(null, android.graphics.Typeface.BOLD);
        amt.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        row.addView(iconBox);
        row.addView(col);
        row.addView(amt);
        row.setOnClickListener(v -> {
            Intent intent = new Intent(this, ExpenseDetailActivity.class);
            intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, e.getId());
            startActivity(intent);
        });
        return row;
    }

    private View buildReceiptRow(Expense r) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView t1 = new TextView(this);
        t1.setText(r.getCategoryName() + " bill");
        t1.setTextSize(14f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        t1.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        String placePart = (r.getPlace() != null && !r.getPlace().isEmpty()) ? r.getPlace() + " · " : "";
        TextView t2 = new TextView(this);
        t2.setText(placePart + MoneyUtils.format(r.getAmountPaise()) + " · " + DateUtils.formatShortDate(r.getDateTime()));
        t2.setTextSize(12f);
        t2.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        col.addView(t1);
        col.addView(t2);

        ImageView thumb = new ImageView(this);
        thumb.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap bmp = BitmapFactory.decodeFile(r.getReceiptPath());
        if (bmp != null) thumb.setImageBitmap(bmp);

        row.addView(col);
        row.addView(thumb);
        row.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReceiptViewerActivity.class);
            intent.putExtra(ReceiptViewerActivity.EXTRA_EXPENSE_ID, r.getId());
            startActivity(intent);
        });
        return row;
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(
                this, selected ? R.color.text_on_accent : R.color.text_primary));
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}