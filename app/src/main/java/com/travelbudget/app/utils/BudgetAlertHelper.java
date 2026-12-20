package com.travelbudget.app.utils;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.ui.BudgetActivity;

/**
 * TravelBudget - Budget Threshold & Exceeded Bottom Alert Sheet (PDF 5 Page 10)
 * @author Yash Parmar
 */
public final class BudgetAlertHelper {

    private BudgetAlertHelper() {
    }

    public static void checkAndShowAlertIfNeeded(Context ctx, long tripId) {
        TripDao tripDao = new TripDao(ctx);
        if (!"1".equals(tripDao.getSetting("budget_alert_enabled", "1"))) {
            return;
        }
        Trip trip = tripDao.getTripById(tripId);
        if (trip == null || trip.isCompleted()) return;

        int usedPct = trip.getBudgetUsedPercent();
        boolean exceeded = usedPct >= 100 && trip.isWarnExceeded();
        boolean near = usedPct >= trip.getWarnPercent();
        if (!exceeded && !near) return;

        long totalBudget = trip.getEffectiveTotalBudgetPaise();
        long remaining = totalBudget - trip.getSpentPaise();
        int duration = Math.max(1, trip.getDurationDays());
        int daysPassed = Math.max(1, Math.min(duration,
                DateUtils.getDayNumber(trip.getStartDate(), System.currentTimeMillis())));
        long projected = (trip.getSpentPaise() / daysPassed) * duration;

        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        int pad = dp(ctx, 20);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(ctx, 24));

        TextView badge = new TextView(ctx);
        badge.setText("!");
        badge.setTextSize(22f);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(ContextCompat.getColor(ctx, exceeded ? R.color.danger_dark : R.color.warning));
        badge.setBackground(circle);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 50), dp(ctx, 50)));
        root.addView(badge);

        TextView title = new TextView(ctx);
        title.setText(exceeded ? "Budget exceeded" : "Budget limit near");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        title.setPadding(0, dp(ctx, 12), 0, dp(ctx, 4));
        root.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText("You have used " + usedPct + "% of the trip budget.");
        sub.setTextSize(13f);
        sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        root.addView(sub);

        LinearLayout infoBox = new LinearLayout(ctx);
        infoBox.setOrientation(LinearLayout.VERTICAL);
        infoBox.setBackgroundResource(R.drawable.bg_card);
        infoBox.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iLp.topMargin = dp(ctx, 14);
        infoBox.setLayoutParams(iLp);

        TextView r1 = new TextView(ctx);
        r1.setText((remaining >= 0 ? "Remaining: " : "Over budget: ") + MoneyUtils.format(Math.abs(remaining)));
        r1.setTextSize(14f);
        r1.setTextColor(ContextCompat.getColor(ctx, remaining < 0 ? R.color.danger : R.color.text_primary));

        TextView r2 = new TextView(ctx);
        r2.setText("Estimated final cost: " + MoneyUtils.format(projected));
        r2.setTextSize(14f);
        r2.setPadding(0, dp(ctx, 6), 0, 0);
        r2.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));

        infoBox.addView(r1);
        infoBox.addView(r2);
        root.addView(infoBox);

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = dp(ctx, 16);
        btnRow.setLayoutParams(bLp);

        MaterialButton btnCont = new MaterialButton(ctx, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCont.setText("Continue");
        btnCont.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        btnCont.setCornerRadius(dp(ctx, 14));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f);
        cLp.setMarginEnd(dp(ctx, 8));
        btnCont.setLayoutParams(cLp);
        btnCont.setOnClickListener(v -> sheet.dismiss());
        btnRow.addView(btnCont);

        MaterialButton btnEdit = new MaterialButton(ctx);
        btnEdit.setText("Edit budget");
        btnEdit.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnEdit.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.primary));
        btnEdit.setCornerRadius(dp(ctx, 14));
        btnEdit.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f));
        btnEdit.setOnClickListener(v -> {
            sheet.dismiss();
            Intent intent = new Intent(ctx, BudgetActivity.class);
            intent.putExtra(BudgetActivity.EXTRA_TRIP_ID, tripId);
            ctx.startActivity(intent);
        });
        btnRow.addView(btnEdit);

        root.addView(btnRow);
        sheet.setContentView(root);
        sheet.show();
    }

    private static int dp(Context ctx, int val) {
        return Math.round(val * ctx.getResources().getDisplayMetrics().density);
    }
}