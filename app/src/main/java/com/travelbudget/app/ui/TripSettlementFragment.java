package com.travelbudget.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.adapters.PendingSettlementAdapter;
import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.databinding.FragmentTripSettlementBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.SettlementItem;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Who Owes Whom & Partial/Full Settlement Tab
 * @author Yash Parmar
 */
public class TripSettlementFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private FragmentTripSettlementBinding binding;
    private SettlementDao settlementDao;
    private PendingSettlementAdapter adapter;
    private long tripId;

    public static TripSettlementFragment newInstance(long tripId) {
        TripSettlementFragment f = new TripSettlementFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripSettlementBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settlementDao = new SettlementDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        adapter = new PendingSettlementAdapter(new PendingSettlementAdapter.OnSettlementActionListener() {
            @Override
            public void onPartialClick(SettlementItem item) {
                showRecordPaymentSheet(item, false);
            }

            @Override
            public void onMarkSettledClick(SettlementItem item) {
                showRecordPaymentSheet(item, true);
            }
        });

        binding.rvPendingSettlements.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPendingSettlements.setAdapter(adapter);

        binding.btnViewBalances.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), BalancesActivity.class);
            intent.putExtra(BalancesActivity.EXTRA_TRIP_ID, tripId);
            startActivity(intent);
        });

        binding.btnSettlementHistory.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SettlementHistoryActivity.class);
            intent.putExtra(SettlementHistoryActivity.EXTRA_TRIP_ID, tripId);
            startActivity(intent);
        });

        loadSettlements();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSettlements();
    }

    public void loadSettlements() {
        if (binding == null || settlementDao == null || tripId <= 0) return;

        List<SettlementItem> pending = settlementDao.getPendingTransfers(tripId);
        List<SettlementItem> settled = settlementDao.getSettledHistory(tripId);

        long pendingSum = 0L;
        for (SettlementItem item : pending) {
            pendingSum += item.getAmountPaise();
        }

        binding.tvPendingTotal.setText(MoneyUtils.format(pendingSum));
        binding.tvPendingSub.setText(pending.size() + (pending.size() == 1 ? " payment" : " payments")
                + " · " + settled.size() + " settled");

        if (pending.isEmpty()) {
            binding.cardAllSettled.setVisibility(View.VISIBLE);
            binding.rvPendingSettlements.setVisibility(View.GONE);
        } else {
            binding.cardAllSettled.setVisibility(View.GONE);
            binding.rvPendingSettlements.setVisibility(View.VISIBLE);
            adapter.submitList(pending);
        }
    }

    private void showRecordPaymentSheet(SettlementItem item, boolean fullAmount) {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView title = new TextView(ctx);
        title.setText(fullAmount ? "Mark settled" : "Record payment");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText(item.getFromName() + " → " + item.getToName()
                + " · Pending " + MoneyUtils.format(item.getAmountPaise()));
        sub.setTextSize(13f);
        sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        EditText etAmount = new EditText(ctx);
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAmount.setText(MoneyUtils.paiseToInputString(item.getAmountPaise()));
        etAmount.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etAmount.setTextSize(18f);
        etAmount.setBackgroundResource(R.drawable.bg_input);
        etAmount.setPadding(dp(14), dp(12), dp(14), dp(12));
        etAmount.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        root.addView(etAmount);

        // Payment Method Chips
        final String[] pickedMethod = {Expense.PAY_UPI};
        String[] methods = {Expense.PAY_UPI, Expense.PAY_CASH, Expense.PAY_CARD};
        LinearLayout payRow = new LinearLayout(ctx);
        payRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams payLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        payLp.topMargin = dp(12);
        payRow.setLayoutParams(payLp);
        root.addView(payRow);

        Runnable[] renderPay = new Runnable[1];
        renderPay[0] = () -> {
            payRow.removeAllViews();
            for (String m : methods) {
                boolean sel = m.equals(pickedMethod[0]);
                TextView chip = new TextView(ctx);
                chip.setText(m);
                chip.setTextSize(13f);
                chip.setGravity(Gravity.CENTER);
                chip.setBackgroundResource(R.drawable.bg_chip_selector);
                chip.setSelected(sel);
                chip.setTextColor(ContextCompat.getColor(ctx, sel ? R.color.text_on_accent : R.color.text_primary));
                chip.setPadding(dp(16), 0, dp(16), 0);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
                clp.setMarginEnd(dp(8));
                chip.setLayoutParams(clp);
                chip.setOnClickListener(v -> {
                    pickedMethod[0] = m;
                    renderPay[0].run();
                });
                payRow.addView(chip);
            }
        };
        renderPay[0].run();

        // Live Paid Now & Still Pending Card
        LinearLayout summaryBox = new LinearLayout(ctx);
        summaryBox.setOrientation(LinearLayout.VERTICAL);
        summaryBox.setBackgroundResource(R.drawable.bg_card);
        summaryBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(12);
        summaryBox.setLayoutParams(sLp);

        TextView tvPaidNow = new TextView(ctx);
        tvPaidNow.setTextSize(13f);
        tvPaidNow.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        TextView tvStillPending = new TextView(ctx);
        tvStillPending.setTextSize(13f);
        tvStillPending.setTextColor(ContextCompat.getColor(ctx, R.color.accent));
        tvStillPending.setPadding(0, dp(4), 0, 0);
        summaryBox.addView(tvPaidNow);
        summaryBox.addView(tvStillPending);
        root.addView(summaryBox);

        Runnable updatePreview = () -> {
            long paid = Math.max(0L, MoneyUtils.parseToPaise(etAmount.getText().toString()));
            long still = Math.max(0L, item.getAmountPaise() - paid);
            tvPaidNow.setText("Paid now: " + MoneyUtils.format(paid));
            tvStillPending.setText("Still pending: " + MoneyUtils.format(still));
        };
        updatePreview.run();

        etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { updatePreview.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(16);
        btnRow.setLayoutParams(rLp);

        MaterialButton btnCancel = new MaterialButton(ctx, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        btnCancel.setCornerRadius(dp(14));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        clp.setMarginEnd(dp(8));
        btnCancel.setLayoutParams(clp);
        btnCancel.setOnClickListener(v -> sheet.dismiss());
        btnRow.addView(btnCancel);

        MaterialButton btnRecord = new MaterialButton(ctx);
        btnRecord.setText("Record");
        btnRecord.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnRecord.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.primary));
        btnRecord.setCornerRadius(dp(14));
        btnRecord.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        btnRecord.setOnClickListener(v -> {
            long paid = MoneyUtils.parseToPaise(etAmount.getText().toString());
            if (paid <= 0 || paid > item.getAmountPaise()) {
                etAmount.setError("Enter ₹1 to " + MoneyUtils.format(item.getAmountPaise()));
                return;
            }
            settlementDao.recordPayment(tripId, item.getFromMemberId(), item.getToMemberId(), paid, pickedMethod[0]);
            Toast.makeText(ctx, "Payment recorded", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
            loadSettlements();
            if (getActivity() instanceof TripDetailsActivity) {
                ((TripDetailsActivity) getActivity()).refreshHeaderFromChild();
            }
        });
        btnRow.addView(btnRecord);

        root.addView(btnRow);
        sheet.setContentView(root);
        sheet.show();
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}