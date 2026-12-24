package com.travelbudget.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.AnalyticsDao;
import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripReportBinding;
import com.travelbudget.app.model.SettlementItem;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;
import com.travelbudget.app.utils.PdfReportGenerator;

import java.util.List;

/**
 * TravelBudget - Trip Report Preview, Report Options & PDF Generator Tab
 * @author Yash Parmar
 */
public class TripReportFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private FragmentTripReportBinding binding;
    private TripDao tripDao;
    private AnalyticsDao analyticsDao;
    private SettlementDao settlementDao;
    private long tripId;
    private Trip trip;

    private final PdfReportGenerator.Options options = new PdfReportGenerator.Options();

    public static TripReportFragment newInstance(long tripId) {
        TripReportFragment f = new TripReportFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());
        analyticsDao = new AnalyticsDao(requireContext());
        settlementDao = new SettlementDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        binding.btnReportOptions.setOnClickListener(v -> showReportOptionsSheet());
        binding.btnReportGeneratePdf.setOnClickListener(v -> generateAndOpenReady());
        binding.btnReportWhatsApp.setOnClickListener(v -> {
            PdfReportGenerator.Result res = PdfReportGenerator.generate(requireContext(), tripId, options);
            if (res != null) {
                PdfReportGenerator.sharePdf(requireContext(), res.privateFilePath, true);
            } else {
                Toast.makeText(requireContext(), "Could not generate report", Toast.LENGTH_SHORT).show();
            }
        });

        loadPreview();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadPreview();
    }

    private void loadPreview() {
        if (binding == null || tripDao == null || tripId <= 0) return;
        trip = tripDao.getTripById(tripId);
        if (trip == null) return;

        binding.tvReportTripTitle.setText(trip.getName() + " · " + trip.getDestination());
        binding.tvReportTotalAmount.setText(MoneyUtils.format(trip.getSpentPaise()));

        String meta = DateUtils.formatDateRange(trip.getStartDate(), trip.getEndDate())
                + " · " + trip.getDurationDays() + " days";
        if (trip.isGroup()) meta += " · " + trip.getMemberCount() + " members";
        binding.tvReportMeta.setText(meta);

        // Categories
        AnalyticsDao.TripAnalytics analytics = analyticsDao.getTripAnalytics(tripId);
        binding.layoutReportCategories.removeAllViews();
        if (analytics.categorySpends.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText("No expenses logged yet.");
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
            binding.layoutReportCategories.addView(tv);
        } else {
            long maxCat = Math.max(1L, analytics.categorySpends.get(0).amountPaise);
            int limit = Math.min(5, analytics.categorySpends.size());
            for (int i = 0; i < limit; i++) {
                AnalyticsDao.CategorySpend cs = analytics.categorySpends.get(i);
                addCategoryBar(cs.name.split(" ")[0], cs.amountPaise, maxCat);
            }
        }

        // Settlement Preview
        if (trip.isGroup()) {
            binding.cardReportSettlement.setVisibility(View.VISIBLE);
            binding.layoutReportSettlements.removeAllViews();
            List<SettlementItem> pending = settlementDao.getPendingTransfers(tripId);
            List<SettlementItem> settled = settlementDao.getSettledHistory(tripId);
            int bills = tripDao.getLinkedBillsCountForTrip(tripId);

            if (pending.isEmpty()) {
                TextView tv = new TextView(requireContext());
                tv.setText("All settled up!");
                tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.success));
                binding.layoutReportSettlements.addView(tv);
            } else {
                for (SettlementItem s : pending) {
                    LinearLayout row = new LinearLayout(requireContext());
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setPadding(0, dp(3), 0, dp(3));

                    TextView left = new TextView(requireContext());
                    left.setText(s.getFromName() + " → " + s.getToName());
                    left.setTextSize(14f);
                    left.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
                    left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView right = new TextView(requireContext());
                    right.setText(MoneyUtils.format(s.getAmountPaise()));
                    right.setTextSize(14f);
                    right.setTypeface(null, android.graphics.Typeface.BOLD);
                    right.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

                    row.addView(left);
                    row.addView(right);
                    binding.layoutReportSettlements.addView(row);
                }
            }

            binding.tvReportSettleStatus.setText(settled.size() + " settled · " + bills + " bills linked");
            binding.tvReportSettleBadge.setText(pending.isEmpty() ? "Settled" : "Pending");
            binding.tvReportSettleBadge.setTextColor(ContextCompat.getColor(
                    requireContext(), pending.isEmpty() ? R.color.success : R.color.warning_light));
        } else {
            binding.cardReportSettlement.setVisibility(View.GONE);
        }
    }

    private void addCategoryBar(String name, long paise, long maxVal) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(3), 0, dp(3));

        TextView tvName = new TextView(requireContext());
        tvName.setText(name);
        tvName.setTextSize(13f);
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvAmt = new TextView(requireContext());
        tvAmt.setText(MoneyUtils.format(paise));
        tvAmt.setTextSize(13f);
        tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

        row.addView(tvName);
        row.addView(tvAmt);

        LinearProgressIndicator bar = new LinearProgressIndicator(requireContext());
        bar.setMax(100);
        bar.setProgress((int) Math.min(100, Math.round((paise * 100.0) / maxVal)));
        bar.setTrackColor(ContextCompat.getColor(requireContext(), R.color.surface_input));
        bar.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.primary));
        bar.setTrackCornerRadius(dp(4));
        bar.setTrackThickness(dp(5));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.bottomMargin = dp(8);
        bar.setLayoutParams(bLp);

        binding.layoutReportCategories.addView(row);
        binding.layoutReportCategories.addView(bar);
    }

    private void showReportOptionsSheet() {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView title = new TextView(ctx);
        title.setText("Report options");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(title);

        SwitchMaterial swDaily = addToggle(ctx, root, "Daily summary", options.includeDailySummary);
        SwitchMaterial swCat = addToggle(ctx, root, "Category breakdown", options.includeCategoryBreakdown);
        SwitchMaterial swMem = addToggle(ctx, root, "Member contributions & shares", options.includeMemberShares);
        SwitchMaterial swSet = addToggle(ctx, root, "Final settlement", options.includeSettlement);
        SwitchMaterial swRec = addToggle(ctx, root, "Receipt references", options.includeReceipts);

        if (trip != null && !trip.isGroup()) {
            swMem.setVisibility(View.GONE);
            swSet.setVisibility(View.GONE);
        }

        TextView lblSize = new TextView(ctx);
        lblSize.setText("PAGE SIZE");
        lblSize.setTextSize(11f);
        lblSize.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        lblSize.setPadding(0, dp(14), 0, dp(8));
        root.addView(lblSize);

        LinearLayout sizeRow = new LinearLayout(ctx);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(sizeRow);

        final boolean[] isA4 = {options.useA4};
        Runnable[] renderSizes = new Runnable[1];
        renderSizes[0] = () -> {
            sizeRow.removeAllViews();
            String[] names = {"A4", "Letter"};
            for (int i = 0; i < 2; i++) {
                final boolean pickA4 = (i == 0);
                boolean sel = isA4[0] == pickA4;
                TextView chip = new TextView(ctx);
                chip.setText(names[i]);
                chip.setTextSize(13f);
                chip.setGravity(Gravity.CENTER);
                chip.setBackgroundResource(R.drawable.bg_chip_selector);
                chip.setSelected(sel);
                chip.setTextColor(ContextCompat.getColor(ctx, sel ? R.color.text_on_accent : R.color.text_primary));
                chip.setPadding(dp(20), 0, dp(20), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
                lp.setMarginEnd(dp(8));
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    isA4[0] = pickA4;
                    renderSizes[0].run();
                });
                sizeRow.addView(chip);
            }
        };
        renderSizes[0].run();

        MaterialButton btnGen = new MaterialButton(ctx);
        btnGen.setText("Generate PDF");
        btnGen.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnGen.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.primary));
        btnGen.setCornerRadius(dp(14));
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        gLp.topMargin = dp(18);
        btnGen.setLayoutParams(gLp);
        btnGen.setOnClickListener(v -> {
            options.includeDailySummary = swDaily.isChecked();
            options.includeCategoryBreakdown = swCat.isChecked();
            options.includeMemberShares = swMem.isChecked();
            options.includeSettlement = swSet.isChecked();
            options.includeReceipts = swRec.isChecked();
            options.useA4 = isA4[0];
            sheet.dismiss();
            generateAndOpenReady();
        });
        root.addView(btnGen);

        sheet.setContentView(root);
        sheet.show();
    }

    private SwitchMaterial addToggle(Context ctx, LinearLayout parent, String label, boolean checked) {
        SwitchMaterial sw = new SwitchMaterial(ctx);
        sw.setText(label);
        sw.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        sw.setChecked(checked);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        lp.topMargin = dp(4);
        sw.setLayoutParams(lp);
        parent.addView(sw);
        return sw;
    }

    private void generateAndOpenReady() {
        PdfReportGenerator.Result res = PdfReportGenerator.generate(requireContext(), tripId, options);
        if (res == null) {
            Toast.makeText(requireContext(), "Failed to generate PDF", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(requireContext(), ReportReadyActivity.class);
        intent.putExtra(ReportReadyActivity.EXTRA_FILE_NAME, res.fileName);
        intent.putExtra(ReportReadyActivity.EXTRA_FILE_PATH, res.privateFilePath);
        intent.putExtra(ReportReadyActivity.EXTRA_FILE_SIZE, res.fileSizeBytes);
        intent.putExtra(ReportReadyActivity.EXTRA_IN_DOCS, res.savedInDocuments);
        startActivity(intent);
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