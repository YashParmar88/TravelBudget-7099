package com.travelbudget.app.utils;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.ui.AddEditExpenseActivity;
import com.travelbudget.app.ui.CreateEditTripActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - 2-Tap Quick Expense Entry Bottom Sheet
 * Remembers recent 5 categories and last payment method.
 *
 * @author Yash Parmar
 */
public final class QuickAddSheet {

    private QuickAddSheet() {
    }

    public static void show(Context context, Runnable onSaved) {
        TripDao tripDao = new TripDao(context);
        ExpenseDao expenseDao = new ExpenseDao(context);

        List<Trip> allTrips = tripDao.getAllTrips(false);
        List<Trip> activeTrips = new ArrayList<>();
        for (Trip t : allTrips) {
            if (!t.isCompleted()) activeTrips.add(t);
        }
        if (activeTrips.isEmpty()) {
            activeTrips.addAll(allTrips);
        }
        if (activeTrips.isEmpty()) {
            Toast.makeText(context, "Create your first trip first!", Toast.LENGTH_SHORT).show();
            context.startActivity(new Intent(context, CreateEditTripActivity.class));
            return;
        }

        List<Category> recentCats = expenseDao.getRecentCategories(5);
        String lastPay = tripDao.getSetting("last_payment_method", Expense.PAY_UPI);

        final long[] selectedTripId = {activeTrips.get(0).getId()};
        final long[] selectedCatId = {recentCats.isEmpty() ? 1L : recentCats.get(0).getId()};
        final String[] selectedPay = {lastPay};

        BottomSheetDialog dialog = new BottomSheetDialog(context);
        int pad = dp(context, 18);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(context, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(context, 24));

        // Top Row: Quick add + Full form / Close
        LinearLayout topRow = new LinearLayout(context);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView title = new TextView(context);
        title.setText("Quick add");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topRow.addView(title);

        TextView btnFullForm = new TextView(context);
        btnFullForm.setText("Full form");
        btnFullForm.setTextSize(13f);
        btnFullForm.setTextColor(ContextCompat.getColor(context, R.color.accent));
        btnFullForm.setPadding(dp(context, 10), dp(context, 8), dp(context, 10), dp(context, 8));
        btnFullForm.setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(context, AddEditExpenseActivity.class);
            intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, selectedTripId[0]);
            context.startActivity(intent);
        });
        topRow.addView(btnFullForm);

        TextView btnClose = new TextView(context);
        btnClose.setText("Close");
        btnClose.setTextSize(13f);
        btnClose.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
        btnClose.setBackgroundResource(R.drawable.bg_pill_tag);
        btnClose.setPadding(dp(context, 14), dp(context, 8), dp(context, 14), dp(context, 8));
        btnClose.setOnClickListener(v -> dialog.dismiss());
        topRow.addView(btnClose);
        root.addView(topRow);

        // Trip Chips (if >1 trip)
        if (activeTrips.size() > 1) {
            root.addView(makeLabel(context, "TRIP"));
            HorizontalScrollView tripScroll = new HorizontalScrollView(context);
            tripScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout tripRow = new LinearLayout(context);
            tripScroll.addView(tripRow);
            root.addView(tripScroll);

            Runnable[] renderTrips = new Runnable[1];
            renderTrips[0] = () -> {
                tripRow.removeAllViews();
                for (Trip t : activeTrips) {
                    TextView chip = makeChip(context, t.getName(), t.getId() == selectedTripId[0]);
                    chip.setOnClickListener(v -> {
                        selectedTripId[0] = t.getId();
                        renderTrips[0].run();
                    });
                    tripRow.addView(chip);
                }
            };
            renderTrips[0].run();
        }

        // Amount Input
        EditText etAmount = new EditText(context);
        etAmount.setHint("₹ 0");
        etAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAmount.setHintTextColor(ContextCompat.getColor(context, R.color.text_muted));
        etAmount.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        etAmount.setTextSize(20f);
        etAmount.setBackgroundResource(R.drawable.bg_input);
        etAmount.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12));
        LinearLayout.LayoutParams amtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 52));
        amtLp.topMargin = dp(context, 12);
        etAmount.setLayoutParams(amtLp);
        root.addView(etAmount);

        // Recent 5 Categories
        root.addView(makeLabel(context, "RECENT CATEGORIES"));
        HorizontalScrollView catScroll = new HorizontalScrollView(context);
        catScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout catRow = new LinearLayout(context);
        catScroll.addView(catRow);
        root.addView(catScroll);

        Runnable[] renderCats = new Runnable[1];
        renderCats[0] = () -> {
            catRow.removeAllViews();
            for (Category c : recentCats) {
                String shortName = c.getName().split(" ")[0];
                TextView chip = makeChip(context, shortName, c.getId() == selectedCatId[0]);
                chip.setOnClickListener(v -> {
                    selectedCatId[0] = c.getId();
                    renderCats[0].run();
                });
                catRow.addView(chip);
            }
        };
        renderCats[0].run();

        // Recent Payment
        root.addView(makeLabel(context, "RECENT PAYMENT"));
        LinearLayout payRow = new LinearLayout(context);
        payRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(payRow);
        String[] payMethods = {Expense.PAY_UPI, Expense.PAY_CASH, Expense.PAY_CARD};
        Runnable[] renderPay = new Runnable[1];
        renderPay[0] = () -> {
            payRow.removeAllViews();
            for (String m : payMethods) {
                TextView chip = makeChip(context, m, m.equalsIgnoreCase(selectedPay[0]));
                chip.setOnClickListener(v -> {
                    selectedPay[0] = m;
                    renderPay[0].run();
                });
                payRow.addView(chip);
            }
        };
        renderPay[0].run();

        // Save in 2 taps Button
        MaterialButton btnSave = new MaterialButton(context);
        btnSave.setText("Save in 2 taps");
        btnSave.setTextColor(ContextCompat.getColor(context, R.color.white));
        btnSave.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.primary));
        btnSave.setCornerRadius(dp(context, 14));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 48));
        btnLp.topMargin = dp(context, 18);
        btnSave.setLayoutParams(btnLp);
        btnSave.setOnClickListener(v -> {
            long paise = MoneyUtils.parseToPaise(etAmount.getText().toString());
            if (paise <= 0) {
                etAmount.setError("Enter amount > ₹0");
                return;
            }
            Trip targetTrip = tripDao.getTripById(selectedTripId[0]);
            if (targetTrip == null) return;
            if (targetTrip.isCompleted()) {
                Toast.makeText(context, "Selected trip is completed/locked.", Toast.LENGTH_SHORT).show();
                return;
            }

            Expense exp = new Expense();
            exp.setTripId(targetTrip.getId());
            exp.setCategoryId(selectedCatId[0]);
            exp.setAmountPaise(paise);
            exp.setDateTime(System.currentTimeMillis());
            exp.setPaymentMethod(selectedPay[0]);
            exp.setReviewStatus(Expense.REVIEW_PENDING);

            List<ExpenseDao.ParticipantShare> shares = new ArrayList<>();
            if (targetTrip.isGroup()) {
                List<Member> members = tripDao.getMembersByTrip(targetTrip.getId());
                if (!members.isEmpty()) {
                    exp.setPayerMemberId(members.get(0).getId());
                    exp.setSplitType(Expense.SPLIT_EQUAL);
                    List<Long> ids = new ArrayList<>();
                    for (Member m : members) ids.add(m.getId());
                    shares = ExpenseDao.buildEqualShares(paise, ids);
                }
            } else {
                exp.setSplitType(Expense.SPLIT_PERSONAL);
            }

            expenseDao.insertExpense(exp, shares);
            Toast.makeText(context, "Expense saved (" + MoneyUtils.format(paise) + ")", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onSaved != null) onSaved.run();
        });
        root.addView(btnSave);

        dialog.setContentView(root);
        dialog.show();
    }

    private static TextView makeLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        tv.setPadding(0, dp(ctx, 14), 0, dp(ctx, 6));
        return tv;
    }

    private static TextView makeChip(Context ctx, String text, boolean selected) {
        TextView chip = new TextView(ctx);
        chip.setText(text);
        chip.setTextSize(13f);
        chip.setGravity(Gravity.CENTER);
        chip.setBackgroundResource(R.drawable.bg_chip_selector);
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(ctx, selected ? R.color.text_on_accent : R.color.text_primary));
        chip.setPadding(dp(ctx, 16), 0, dp(ctx, 16), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 44));
        lp.setMarginEnd(dp(ctx, 8));
        chip.setLayoutParams(lp);
        return chip;
    }

    private static int dp(Context ctx, int val) {
        return Math.round(val * ctx.getResources().getDisplayMetrics().density);
    }
}