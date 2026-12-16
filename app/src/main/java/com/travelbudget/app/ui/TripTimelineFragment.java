package com.travelbudget.app.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripTimelineBinding;
import com.travelbudget.app.databinding.ItemTimelineDayBinding;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TravelBudget - Day-wise Chronological Timeline & Filter/Sort Sheet
 * @author Yash Parmar
 */
public class TripTimelineFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";
    private static final long ONE_DAY_MS = 24L * 60L * 60L * 1000L;

    private static final int DATE_ALL = 0;
    private static final int DATE_TODAY = 1;
    private static final int DATE_YESTERDAY = 2;
    private static final int DATE_CUSTOM = 3;

    private static final int SORT_NEWEST = 0;
    private static final int SORT_OLDEST = 1;
    private static final int SORT_HIGHEST = 2;

    private static class DaySection {
        String label;
        int dayNumber;
        long dayStartMs;
        long totalPaise;
        List<Expense> expenses = new ArrayList<>();
    }

    private FragmentTripTimelineBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;
    private long tripId;
    private Trip trip;
    private DayAdapter adapter;

    private int dateFilter = DATE_ALL;
    private long customDateStartMs = 0L;
    private long filterCategoryId = -1L;
    private long filterMemberId = -1L;
    private String filterPayment = "";
    private int sortMode = SORT_NEWEST;

    public static TripTimelineFragment newInstance(long tripId) {
        TripTimelineFragment f = new TripTimelineFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripTimelineBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());
        expenseDao = new ExpenseDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        adapter = new DayAdapter();
        binding.rvTimelineDays.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTimelineDays.setAdapter(adapter);

        binding.chipTimeAll.setOnClickListener(v -> {
            resetFilters();
            loadTimeline();
        });
        binding.chipTimeCategory.setOnClickListener(v -> showFilterSheet());
        binding.chipTimeMember.setOnClickListener(v -> showFilterSheet());
        binding.chipTimePayment.setOnClickListener(v -> showFilterSheet());
        binding.btnTimelineFilterSheet.setOnClickListener(v -> showFilterSheet());

        loadTimeline();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTimeline();
    }

    private void resetFilters() {
        dateFilter = DATE_ALL;
        customDateStartMs = 0L;
        filterCategoryId = -1L;
        filterMemberId = -1L;
        filterPayment = "";
        sortMode = SORT_NEWEST;
    }

    private boolean hasActiveFilter() {
        return dateFilter != DATE_ALL || filterCategoryId > 0
                || filterMemberId > 0 || !filterPayment.isEmpty();
    }

    public void loadTimeline() {
        if (binding == null || tripDao == null || tripId <= 0) return;
        trip = tripDao.getTripById(tripId);
        if (trip == null) return;

        binding.chipTimeMember.setVisibility(trip.isGroup() ? View.VISIBLE : View.GONE);
        styleChip(binding.chipTimeAll, !hasActiveFilter());
        styleChip(binding.chipTimeCategory, filterCategoryId > 0);
        styleChip(binding.chipTimeMember, filterMemberId > 0);
        styleChip(binding.chipTimePayment, !filterPayment.isEmpty());

        List<Expense> all = expenseDao.getExpensesForTrip(tripId);
        long todayStart = DateUtils.startOfDay(System.currentTimeMillis());
        long yesterdayStart = DateUtils.startOfDay(todayStart - ONE_DAY_MS / 2L);

        List<Expense> filtered = new ArrayList<>();
        for (Expense e : all) {
            long expDay = DateUtils.startOfDay(e.getDateTime());
            if (dateFilter == DATE_TODAY && expDay != todayStart) continue;
            if (dateFilter == DATE_YESTERDAY && expDay != yesterdayStart) continue;
            if (dateFilter == DATE_CUSTOM && expDay != customDateStartMs) continue;
            if (filterCategoryId > 0 && e.getCategoryId() != filterCategoryId) continue;
            if (filterMemberId > 0 && e.getPayerMemberId() != filterMemberId) continue;
            if (!filterPayment.isEmpty() && !filterPayment.equalsIgnoreCase(e.getPaymentMethod())) continue;
            filtered.add(e);
        }

        // Group expenses by startOfDay
        Map<Long, List<Expense>> byDay = new LinkedHashMap<>();
        for (Expense e : filtered) {
            long dayKey = DateUtils.startOfDay(e.getDateTime());
            if (!byDay.containsKey(dayKey)) {
                byDay.put(dayKey, new ArrayList<>());
            }
            byDay.get(dayKey).add(e);
        }

        List<DaySection> sections = new ArrayList<>();
        if (!hasActiveFilter()) {
            long tripStart = DateUtils.startOfDay(trip.getStartDate());
            int totalDays = Math.max(1, trip.getDurationDays());
            int maxDayToShow = trip.isCompleted()
                    ? totalDays
                    : Math.max(1, Math.min(totalDays, DateUtils.getDayNumber(tripStart, System.currentTimeMillis())));

            for (int d = 1; d <= maxDayToShow; d++) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(tripStart);
                cal.add(Calendar.DAY_OF_MONTH, d - 1);
                long dayMs = DateUtils.startOfDay(cal.getTimeInMillis());

                DaySection sec = new DaySection();
                sec.dayNumber = d;
                sec.dayStartMs = dayMs;
                sec.label = "DAY " + d + " · " + DateUtils.formatShortDate(dayMs).toUpperCase();
                if (byDay.containsKey(dayMs)) {
                    sec.expenses.addAll(byDay.remove(dayMs));
                }
                sortAndSumSection(sec);
                sections.add(sec);
            }

            // Include any expenses logged outside trip dates so none are hidden
            for (Map.Entry<Long, List<Expense>> entry : byDay.entrySet()) {
                DaySection sec = new DaySection();
                sec.dayNumber = DateUtils.getDayNumber(tripStart, entry.getKey());
                sec.dayStartMs = entry.getKey();
                sec.label = DateUtils.formatShortDate(entry.getKey()).toUpperCase() + " (OUTSIDE DATES)";
                sec.expenses.addAll(entry.getValue());
                sortAndSumSection(sec);
                sections.add(sec);
            }
        } else {
            long tripStart = DateUtils.startOfDay(trip.getStartDate());
            for (Map.Entry<Long, List<Expense>> entry : byDay.entrySet()) {
                DaySection sec = new DaySection();
                sec.dayNumber = DateUtils.getDayNumber(tripStart, entry.getKey());
                sec.dayStartMs = entry.getKey();
                String prefix = sec.dayNumber >= 1 && sec.dayNumber <= trip.getDurationDays()
                        ? ("DAY " + sec.dayNumber + " · ") : "";
                sec.label = prefix + DateUtils.formatShortDate(entry.getKey()).toUpperCase();
                sec.expenses.addAll(entry.getValue());
                sortAndSumSection(sec);
                sections.add(sec);
            }
        }

        Collections.sort(sections, (a, b) -> {
            if (sortMode == SORT_OLDEST) {
                return Long.compare(a.dayStartMs, b.dayStartMs);
            } else if (sortMode == SORT_HIGHEST) {
                return Long.compare(b.totalPaise, a.totalPaise);
            }
            return Long.compare(b.dayStartMs, a.dayStartMs);
        });

        if (sections.isEmpty()) {
            binding.tvTimelineEmpty.setVisibility(View.VISIBLE);
            binding.rvTimelineDays.setVisibility(View.GONE);
        } else {
            binding.tvTimelineEmpty.setVisibility(View.GONE);
            binding.rvTimelineDays.setVisibility(View.VISIBLE);
            adapter.submitList(sections);
        }
    }

    private void sortAndSumSection(DaySection sec) {
        long sum = 0L;
        for (Expense e : sec.expenses) {
            sum += e.getAmountPaise();
        }
        sec.totalPaise = sum;

        Collections.sort(sec.expenses, (a, b) -> {
            if (sortMode == SORT_OLDEST) {
                return Long.compare(a.getDateTime(), b.getDateTime());
            } else if (sortMode == SORT_HIGHEST) {
                return Long.compare(b.getAmountPaise(), a.getAmountPaise());
            }
            return Long.compare(b.getDateTime(), a.getDateTime());
        });
    }

    private void showFilterSheet() {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(ctx);
        title.setText("Filter & sort");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topRow.addView(title);

        TextView btnReset = new TextView(ctx);
        btnReset.setText("Reset");
        btnReset.setTextSize(13f);
        btnReset.setTextColor(ContextCompat.getColor(ctx, R.color.accent));
        btnReset.setBackgroundResource(R.drawable.bg_pill_tag);
        btnReset.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnReset.setOnClickListener(v -> {
            resetFilters();
            sheet.dismiss();
            loadTimeline();
        });
        topRow.addView(btnReset);
        root.addView(topRow);

        // Working copies
        final int[] tempDate = {dateFilter};
        final long[] tempCustomDate = {customDateStartMs};
        final long[] tempCat = {filterCategoryId};
        final long[] tempMember = {filterMemberId};
        final String[] tempPay = {filterPayment};
        final int[] tempSort = {sortMode};

        // DATE
        root.addView(makeLabel(ctx, "DATE"));
        LinearLayout dateRow = makeScrollRow(ctx, root);

        // CATEGORY
        root.addView(makeLabel(ctx, "CATEGORY"));
        LinearLayout catRow = makeScrollRow(ctx, root);
        List<Category> cats = tripDao.getAllCategories();

        // MEMBER (Group only)
        LinearLayout memRow = null;
        List<Member> members = new ArrayList<>();
        if (trip != null && trip.isGroup()) {
            root.addView(makeLabel(ctx, "MEMBER"));
            memRow = makeScrollRow(ctx, root);
            members.addAll(tripDao.getMembersByTrip(tripId));
        }
        final LinearLayout finalMemRow = memRow;

        // PAYMENT
        root.addView(makeLabel(ctx, "PAYMENT"));
        LinearLayout payRow = makeScrollRow(ctx, root);

        // SORT
        root.addView(makeLabel(ctx, "SORT"));
        LinearLayout sortRow = makeScrollRow(ctx, root);

        Runnable[] renderAll = new Runnable[1];
        renderAll[0] = () -> {
            dateRow.removeAllViews();
            String[] dNames = {"All", "Today", "Yesterday",
                    tempDate[0] == DATE_CUSTOM ? DateUtils.formatShortDate(tempCustomDate[0]) : "Pick date"};
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                TextView c = makeSheetChip(ctx, dNames[i], tempDate[0] == idx);
                c.setOnClickListener(v -> {
                    if (idx == DATE_CUSTOM) {
                        Calendar cal = Calendar.getInstance();
                        new DatePickerDialog(ctx, (view, y, m, d) -> {
                            Calendar picked = Calendar.getInstance();
                            picked.set(y, m, d, 0, 0, 0);
                            tempCustomDate[0] = DateUtils.startOfDay(picked.getTimeInMillis());
                            tempDate[0] = DATE_CUSTOM;
                            renderAll[0].run();
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
                    } else {
                        tempDate[0] = idx;
                        renderAll[0].run();
                    }
                });
                dateRow.addView(c);
            }

            catRow.removeAllViews();
            TextView allCat = makeSheetChip(ctx, "All", tempCat[0] <= 0);
            allCat.setOnClickListener(v -> { tempCat[0] = -1L; renderAll[0].run(); });
            catRow.addView(allCat);
            for (Category cat : cats) {
                TextView c = makeSheetChip(ctx, cat.getName().split(" ")[0], tempCat[0] == cat.getId());
                c.setOnClickListener(v -> { tempCat[0] = cat.getId(); renderAll[0].run(); });
                catRow.addView(c);
            }

            if (finalMemRow != null) {
                finalMemRow.removeAllViews();
                TextView allMem = makeSheetChip(ctx, "All", tempMember[0] <= 0);
                allMem.setOnClickListener(v -> { tempMember[0] = -1L; renderAll[0].run(); });
                finalMemRow.addView(allMem);
                for (Member m : members) {
                    TextView c = makeSheetChip(ctx, m.getName(), tempMember[0] == m.getId());
                    c.setOnClickListener(v -> { tempMember[0] = m.getId(); renderAll[0].run(); });
                    finalMemRow.addView(c);
                }
            }

            payRow.removeAllViews();
            String[] pays = {"", Expense.PAY_UPI, Expense.PAY_CASH, Expense.PAY_CARD};
            String[] payLbls = {"All", "UPI", "Cash", "Card"};
            for (int i = 0; i < pays.length; i++) {
                final String pVal = pays[i];
                TextView c = makeSheetChip(ctx, payLbls[i], pVal.equals(tempPay[0]));
                c.setOnClickListener(v -> { tempPay[0] = pVal; renderAll[0].run(); });
                payRow.addView(c);
            }

            sortRow.removeAllViews();
            String[] sLbls = {"Newest", "Oldest", "Highest"};
            for (int i = 0; i < sLbls.length; i++) {
                final int sIdx = i;
                TextView c = makeSheetChip(ctx, sLbls[i], tempSort[0] == sIdx);
                c.setOnClickListener(v -> { tempSort[0] = sIdx; renderAll[0].run(); });
                sortRow.addView(c);
            }
        };
        renderAll[0].run();

        MaterialButton btnApply = new MaterialButton(ctx);
        btnApply.setText("Apply filters");
        btnApply.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnApply.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.primary));
        btnApply.setCornerRadius(dp(14));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        btnLp.topMargin = dp(18);
        btnApply.setLayoutParams(btnLp);
        btnApply.setOnClickListener(v -> {
            dateFilter = tempDate[0];
            customDateStartMs = tempCustomDate[0];
            filterCategoryId = tempCat[0];
            filterMemberId = tempMember[0];
            filterPayment = tempPay[0];
            sortMode = tempSort[0];
            sheet.dismiss();
            loadTimeline();
        });
        root.addView(btnApply);

        sheet.setContentView(root);
        sheet.show();
    }

    private LinearLayout makeScrollRow(Context ctx, LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(row);
        parent.addView(scroll);
        return row;
    }

    private TextView makeLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        tv.setPadding(0, dp(12), 0, dp(6));
        return tv;
    }

    private TextView makeSheetChip(Context ctx, String text, boolean selected) {
        TextView chip = new TextView(ctx);
        chip.setText(text);
        chip.setTextSize(13f);
        chip.setGravity(Gravity.CENTER);
        chip.setBackgroundResource(R.drawable.bg_chip_selector);
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(ctx, selected ? R.color.text_on_accent : R.color.text_primary));
        chip.setPadding(dp(16), 0, dp(16), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        lp.setMarginEnd(dp(8));
        chip.setLayoutParams(lp);
        return chip;
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class DayAdapter extends RecyclerView.Adapter<DayAdapter.VH> {
        private final List<DaySection> items = new ArrayList<>();

        void submitList(List<DaySection> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemTimelineDayBinding b = ItemTimelineDayBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new VH(b);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            DaySection sec = items.get(pos);
            h.b.tvDayHeaderLabel.setText(sec.label);
            h.b.tvDayHeaderTotal.setText(MoneyUtils.format(sec.totalPaise));

            if (sec.expenses.isEmpty()) {
                h.b.cardDayExpenses.setVisibility(View.GONE);
                h.b.cardEmptyDay.setVisibility(View.VISIBLE);
                h.b.tvEmptyDayTitle.setText("No expenses on Day " + sec.dayNumber);
                h.b.btnEmptyDayAdd.setVisibility(trip != null && trip.isCompleted() ? View.GONE : View.VISIBLE);
                h.b.btnEmptyDayAdd.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), AddEditExpenseActivity.class);
                    intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId);
                    intent.putExtra(AddEditExpenseActivity.EXTRA_DEFAULT_DATE_MS, sec.dayStartMs + 12L * 60L * 60L * 1000L);
                    startActivity(intent);
                });
            } else {
                h.b.cardEmptyDay.setVisibility(View.GONE);
                h.b.cardDayExpenses.setVisibility(View.VISIBLE);
                h.b.layoutDayExpenseRows.removeAllViews();

                for (Expense e : sec.expenses) {
                    LinearLayout row = new LinearLayout(requireContext());
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(0, dp(8), 0, dp(8));

                    LinearLayout iconBox = new LinearLayout(requireContext());
                    iconBox.setGravity(Gravity.CENTER);
                    iconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
                    GradientDrawable gd = new GradientDrawable();
                    gd.setCornerRadius(dp(10));
                    try {
                        gd.setColor(Color.parseColor(e.getCategoryColor()));
                    } catch (Exception ex) {
                        gd.setColor(ContextCompat.getColor(requireContext(), R.color.primary));
                    }
                    iconBox.setBackground(gd);

                    ImageView iv = new ImageView(requireContext());
                    iv.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
                    iv.setImageResource(ExpenseAdapter.getIconRes(e.getCategoryIcon()));
                    iv.setColorFilter(ContextCompat.getColor(requireContext(), R.color.white));
                    iconBox.addView(iv);

                    LinearLayout textCol = new LinearLayout(requireContext());
                    textCol.setOrientation(LinearLayout.VERTICAL);
                    LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    tLp.setMarginStart(dp(12));
                    tLp.setMarginEnd(dp(8));
                    textCol.setLayoutParams(tLp);

                    TextView tvCat = new TextView(requireContext());
                    tvCat.setText(e.getCategoryName());
                    tvCat.setTextSize(14f);
                    tvCat.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvCat.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

                    String sub = (e.getPayerName() != null && !e.getPayerName().isEmpty() ? e.getPayerName() + " · " : "")
                            + DateUtils.formatTime(e.getDateTime());
                    TextView tvSub = new TextView(requireContext());
                    tvSub.setText(sub);
                    tvSub.setTextSize(12f);
                    tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));

                    textCol.addView(tvCat);
                    textCol.addView(tvSub);

                    TextView tvAmt = new TextView(requireContext());
                    tvAmt.setText(MoneyUtils.format(e.getAmountPaise()));
                    tvAmt.setTextSize(15f);
                    tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

                    row.addView(iconBox);
                    row.addView(textCol);
                    row.addView(tvAmt);
                    row.setOnClickListener(v -> {
                        Intent intent = new Intent(requireContext(), ExpenseDetailActivity.class);
                        intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, e.getId());
                        startActivity(intent);
                    });
                    h.b.layoutDayExpenseRows.addView(row);
                }
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemTimelineDayBinding b;
            VH(ItemTimelineDayBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }
}