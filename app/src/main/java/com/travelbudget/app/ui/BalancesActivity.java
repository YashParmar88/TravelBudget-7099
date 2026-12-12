package com.travelbudget.app.ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.databinding.ActivityBalancesBinding;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Group Balances Tally & Net Position Bars
 * @author Yash Parmar
 */
public class BalancesActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";

    private ActivityBalancesBinding binding;
    private ExpenseDao expenseDao;
    private long tripId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityBalancesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootBalances, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        expenseDao = new ExpenseDao(this);
        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        if (tripId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnBackToSettlement.setOnClickListener(v -> finish());
        loadBalances();
    }

    private void loadBalances() {
        List<Member> members = expenseDao.getMemberSummariesForTrip(tripId);
        long totalPaid = 0L;
        long totalShares = 0L;
        long maxAbsNet = 1L;

        for (Member m : members) {
            totalPaid += m.getPaidPaise();
            totalShares += m.getSharePaise();
            long absNet = Math.abs(m.getNetPaise());
            if (absNet > maxAbsNet) maxAbsNet = absNet;
        }

        binding.tvBalancesTotalSpend.setText(MoneyUtils.format(totalPaid));
        binding.tvBalancesTotalPaid.setText(MoneyUtils.format(totalPaid));
        binding.tvBalancesTotalShares.setText(MoneyUtils.format(totalShares));
        binding.tvBalancesNetSum.setText(MoneyUtils.format(totalPaid - totalShares));

        binding.layoutBalancesList.removeAllViews();
        for (Member m : members) {
            long net = m.getNetPaise();

            LinearLayout rowTop = new LinearLayout(this);
            rowTop.setOrientation(LinearLayout.HORIZONTAL);
            rowTop.setPadding(0, dp(6), 0, dp(4));

            TextView tvName = new TextView(this);
            tvName.setText(m.getName());
            tvName.setTextSize(14f);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvNet = new TextView(this);
            tvNet.setText(MoneyUtils.formatSigned(net));
            tvNet.setTextSize(14f);
            tvNet.setTypeface(null, android.graphics.Typeface.BOLD);
            int netColor = net > 0 ? R.color.success : (net < 0 ? R.color.danger : R.color.text_muted);
            tvNet.setTextColor(ContextCompat.getColor(this, netColor));

            rowTop.addView(tvName);
            rowTop.addView(tvNet);

            LinearProgressIndicator bar = new LinearProgressIndicator(this);
            bar.setMax(100);
            int pct = (int) Math.round((Math.abs(net) * 100.0) / maxAbsNet);
            bar.setProgress(pct);
            bar.setTrackColor(ContextCompat.getColor(this, R.color.surface_input));
            bar.setIndicatorColor(ContextCompat.getColor(this, net >= 0 ? R.color.success_dark : R.color.primary));
            bar.setTrackThickness(dp(6));
            bar.setTrackCornerRadius(dp(4));
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            barLp.bottomMargin = dp(8);
            bar.setLayoutParams(barLp);

            binding.layoutBalancesList.addView(rowTop);
            binding.layoutBalancesList.addView(bar);
        }
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}