package com.travelbudget.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripExpensesBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TravelBudget - Trip Expenses List Tab (Search, Filter, Swipe Edit/Delete + Undo)
 * @author Yash Parmar
 */
public class TripExpensesFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_UPI = 2;
    private static final int FILTER_CASH = 3;
    private static final int FILTER_CARD = 4;

    private FragmentTripExpensesBinding binding;
    private ExpenseDao expenseDao;
    private TripDao tripDao;
    private ExpenseAdapter adapter;
    private long tripId;
    private Trip trip;

    private final List<Expense> allExpenses = new ArrayList<>();
    private int currentFilter = FILTER_ALL;
    private String searchQuery = "";

    public static TripExpensesFragment newInstance(long tripId) {
        TripExpensesFragment f = new TripExpensesFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripExpensesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        expenseDao = new ExpenseDao(requireContext());
        tripDao = new TripDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        adapter = new ExpenseAdapter(expense -> {
            Intent intent = new Intent(requireContext(), ExpenseDetailActivity.class);
            intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, expense.getId());
            startActivity(intent);
        });

        binding.rvTripExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTripExpenses.setAdapter(adapter);
        attachSwipe();

        binding.chipExpAll.setOnClickListener(v -> { currentFilter = FILTER_ALL; applyFilters(); });
        binding.chipExpToday.setOnClickListener(v -> { currentFilter = FILTER_TODAY; applyFilters(); });
        binding.chipExpUpi.setOnClickListener(v -> { currentFilter = FILTER_UPI; applyFilters(); });
        binding.chipExpCash.setOnClickListener(v -> { currentFilter = FILTER_CASH; applyFilters(); });
        binding.chipExpCard.setOnClickListener(v -> { currentFilter = FILTER_CARD; applyFilters(); });

        binding.etSearchExpenses.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ENGLISH) : "";
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadExpenses();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void attachSwipe() {
        ItemTouchHelper.SimpleCallback cb = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                if (pos < 0 || pos >= adapter.getItemCount()) return;
                Expense exp = adapter.getItemAt(pos);
                adapter.notifyItemChanged(pos);

                if (trip != null && trip.isCompleted()) {
                    Toast.makeText(requireContext(), "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (direction == ItemTouchHelper.RIGHT) {
                    Intent intent = new Intent(requireContext(), AddEditExpenseActivity.class);
                    intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId);
                    intent.putExtra(AddEditExpenseActivity.EXTRA_EXPENSE_ID, exp.getId());
                    startActivity(intent);
                } else {
                    confirmDelete(exp);
                }
            }
        };
        new ItemTouchHelper(cb).attachToRecyclerView(binding.rvTripExpenses);
    }

    private void confirmDelete(Expense exp) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete this expense?")
                .setMessage("Shares and settlement will be recalculated.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    List<ExpenseDao.ParticipantShare> savedShares = expenseDao.getParticipantShares(exp.getId());
                    expenseDao.deleteExpense(exp.getId());
                    loadExpenses();
                    if (getActivity() instanceof TripDetailsActivity) {
                        ((TripDetailsActivity) getActivity()).refreshHeaderFromChild();
                    }

                    Snackbar.make(binding.getRoot(), "Expense deleted", Snackbar.LENGTH_LONG)
                            .setAction("Undo", v -> {
                                expenseDao.insertExpense(exp, savedShares);
                                loadExpenses();
                                if (getActivity() instanceof TripDetailsActivity) {
                                    ((TripDetailsActivity) getActivity()).refreshHeaderFromChild();
                                }
                            }).show();
                })
                .show();
    }

    public void loadExpenses() {
        if (binding == null || expenseDao == null || tripId <= 0) return;
        trip = tripDao.getTripById(tripId);
        allExpenses.clear();
        allExpenses.addAll(expenseDao.getExpensesForTrip(tripId));
        applyFilters();
    }

    private void applyFilters() {
        styleChip(binding.chipExpAll, currentFilter == FILTER_ALL);
        styleChip(binding.chipExpToday, currentFilter == FILTER_TODAY);
        styleChip(binding.chipExpUpi, currentFilter == FILTER_UPI);
        styleChip(binding.chipExpCash, currentFilter == FILTER_CASH);
        styleChip(binding.chipExpCard, currentFilter == FILTER_CARD);

        long todayStart = DateUtils.startOfDay(System.currentTimeMillis());
        long todayEnd = DateUtils.endOfDay(System.currentTimeMillis());

        List<Expense> filtered = new ArrayList<>();
        long totalPaise = 0L;

        for (Expense e : allExpenses) {
            if (currentFilter == FILTER_TODAY && (e.getDateTime() < todayStart || e.getDateTime() > todayEnd)) continue;
            if (currentFilter == FILTER_UPI && !Expense.PAY_UPI.equalsIgnoreCase(e.getPaymentMethod())) continue;
            if (currentFilter == FILTER_CASH && !Expense.PAY_CASH.equalsIgnoreCase(e.getPaymentMethod())) continue;
            if (currentFilter == FILTER_CARD && !Expense.PAY_CARD.equalsIgnoreCase(e.getPaymentMethod())) continue;

            if (!searchQuery.isEmpty()) {
                String cat = e.getCategoryName() != null ? e.getCategoryName().toLowerCase(Locale.ENGLISH) : "";
                String place = e.getPlace() != null ? e.getPlace().toLowerCase(Locale.ENGLISH) : "";
                String note = e.getNotes() != null ? e.getNotes().toLowerCase(Locale.ENGLISH) : "";
                String amt = MoneyUtils.paiseToInputString(e.getAmountPaise());
                if (!cat.contains(searchQuery) && !place.contains(searchQuery)
                        && !note.contains(searchQuery) && !amt.contains(searchQuery)) {
                    continue;
                }
            }
            filtered.add(e);
            totalPaise += e.getAmountPaise();
        }

        binding.tvExpenseListCount.setText(filtered.size() + (filtered.size() == 1 ? " expense" : " expenses"));
        binding.tvExpenseListTotal.setText(MoneyUtils.format(totalPaise));

        if (filtered.isEmpty()) {
            binding.cardEmptyExpenses.setVisibility(View.VISIBLE);
            binding.rvTripExpenses.setVisibility(View.GONE);
        } else {
            binding.cardEmptyExpenses.setVisibility(View.GONE);
            binding.rvTripExpenses.setVisibility(View.VISIBLE);
            adapter.submitList(filtered);
        }
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}