package com.travelbudget.app.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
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
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityAddEditExpenseBinding;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.CategoryEditorSheet;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TravelBudget - Add & Edit Expense Screen (Personal & Group)
 * @author Yash Parmar
 */
public class AddEditExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";
    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    private ActivityAddEditExpenseBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;

    private long tripId;
    private long editExpenseId = -1L;
    private Trip trip;
    private Expense existingExpense;

    private List<Category> categories = new ArrayList<>();
    private List<Member> members = new ArrayList<>();

    private long selectedCategoryId = -1L;
    private long selectedDateTimeMs;
    private String selectedPayment = Expense.PAY_UPI;
    private long selectedPayerId = 0L;
    private final Set<Long> selectedParticipantIds = new HashSet<>();
    private String selectedSplitType = Expense.SPLIT_EQUAL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityAddEditExpenseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAddExpense, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        expenseDao = new ExpenseDao(this);

        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        editExpenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1L);

        trip = tripDao.getTripById(tripId);
        if (trip == null) {
            finish();
            return;
        }

        categories = tripDao.getAllCategories();
        if (!categories.isEmpty()) {
            selectedCategoryId = categories.get(0).getId();
        }
        selectedDateTimeMs = System.currentTimeMillis();
        selectedPayment = tripDao.getSetting("last_payment_method", Expense.PAY_UPI);

        if (trip.isGroup()) {
            members = tripDao.getMembersByTrip(tripId);
            if (!members.isEmpty()) {
                selectedPayerId = members.get(0).getId();
                for (Member m : members) {
                    selectedParticipantIds.add(m.getId());
                }
            }
            selectedSplitType = Expense.SPLIT_EQUAL;
        } else {
            selectedSplitType = Expense.SPLIT_PERSONAL;
        }

        if (editExpenseId > 0) {
            loadExistingExpense();
        }

        setupClicks();
        renderCategoryGrid();
        renderDateTime();
        renderPaymentChips();
        renderGroupSection();
    }

    private void loadExistingExpense() {
        existingExpense = expenseDao.getExpenseById(editExpenseId);
        if (existingExpense == null) {
            finish();
            return;
        }
        binding.tvScreenTitle.setText("Edit expense");
        binding.btnSaveExpense.setText("Save changes");
        binding.btnDeleteExpense.setVisibility(View.VISIBLE);

        binding.etAmount.setText(MoneyUtils.paiseToInputString(existingExpense.getAmountPaise()));
        selectedCategoryId = existingExpense.getCategoryId();
        selectedDateTimeMs = existingExpense.getDateTime();
        selectedPayment = existingExpense.getPaymentMethod();
        if (existingExpense.getPlace() != null) binding.etPlace.setText(existingExpense.getPlace());
        if (existingExpense.getNotes() != null) binding.etNotes.setText(existingExpense.getNotes());

        if (trip.isGroup()) {
            selectedPayerId = existingExpense.getPayerMemberId();
            selectedSplitType = existingExpense.getSplitType();
            selectedParticipantIds.clear();
            List<ExpenseDao.ParticipantShare> shares = expenseDao.getParticipantShares(editExpenseId);
            for (ExpenseDao.ParticipantShare ps : shares) {
                selectedParticipantIds.add(ps.memberId);
            }
            if (selectedParticipantIds.isEmpty() && !members.isEmpty()) {
                selectedParticipantIds.add(members.get(0).getId());
            }
        }
    }

    private void setupClicks() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvDateTime.setOnClickListener(v -> pickDateTime());

        binding.chipPayCash.setOnClickListener(v -> { selectedPayment = Expense.PAY_CASH; renderPaymentChips(); });
        binding.chipPayUpi.setOnClickListener(v -> { selectedPayment = Expense.PAY_UPI; renderPaymentChips(); });
        binding.chipPayCard.setOnClickListener(v -> { selectedPayment = Expense.PAY_CARD; renderPaymentChips(); });

        binding.chipSplitEqual.setOnClickListener(v -> {
            selectedSplitType = Expense.SPLIT_EQUAL;
            if (selectedParticipantIds.isEmpty()) {
                for (Member m : members) selectedParticipantIds.add(m.getId());
            }
            renderGroupSection();
        });

        binding.chipSplitPersonal.setOnClickListener(v -> {
            selectedSplitType = Expense.SPLIT_PERSONAL;
            selectedParticipantIds.clear();
            selectedParticipantIds.add(selectedPayerId);
            renderGroupSection();
        });

        binding.etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tvAmountError.setVisibility(View.GONE);
                updateSplitPreview();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnBillPhoto.setOnClickListener(v ->
                Toast.makeText(this, "Camera & Gallery Bills coming on Day 16!", Toast.LENGTH_SHORT).show()
        );

        binding.btnSaveExpense.setOnClickListener(v -> attemptSave());

        binding.btnDeleteExpense.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete this expense?")
                .setMessage("Shares and settlement will be recalculated.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    expenseDao.deleteExpense(editExpenseId);
                    Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show());
    }

    private void renderCategoryGrid() {
        binding.gridCategories.removeAllViews();
        for (Category cat : categories) {
            binding.gridCategories.addView(buildCategoryTile(cat, false));
        }
        Category customBtn = new Category(-1L, "Custom", "tag", "#1A2742", false);
        binding.gridCategories.addView(buildCategoryTile(customBtn, true));
    }

    private View buildCategoryTile(Category cat, boolean isCustomTile) {
        boolean selected = !isCustomTile && cat.getId() == selectedCategoryId;

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        int pad = dp(8);
        tile.setPadding(pad, dp(10), pad, dp(10));

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        int m = dp(4);
        lp.setMargins(m, m, m, m);
        tile.setLayoutParams(lp);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(ContextCompat.getColor(this, selected ? R.color.accent : R.color.card_bg));
        bg.setStroke(dp(1), ContextCompat.getColor(this, selected ? R.color.accent : R.color.card_border));
        tile.setBackground(bg);

        LinearLayout iconBox = new LinearLayout(this);
        iconBox.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        iconBox.setLayoutParams(boxLp);
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setCornerRadius(dp(10));
        try {
            boxBg.setColor(Color.parseColor(cat.getColor()));
        } catch (Exception e) {
            boxBg.setColor(ContextCompat.getColor(this, R.color.surface_input));
        }
        iconBox.setBackground(boxBg);

        if (isCustomTile) {
            TextView plus = new TextView(this);
            plus.setText("+");
            plus.setTextColor(ContextCompat.getColor(this, R.color.accent));
            plus.setTextSize(18f);
            iconBox.addView(plus);
        } else {
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
            iv.setImageResource(ExpenseAdapter.getIconRes(cat.getIcon()));
            iv.setColorFilter(ContextCompat.getColor(this, R.color.white));
            iconBox.addView(iv);
        }

        TextView label = new TextView(this);
        String shortName = cat.getName().split(" ")[0];
        if (shortName.equalsIgnoreCase("Other")) shortName = "Other";
        label.setText(isCustomTile ? "Custom" : shortName);
        label.setTextSize(11f);
        label.setMaxLines(1);
        label.setPadding(0, dp(6), 0, 0);
        label.setTextColor(ContextCompat.getColor(this, selected ? R.color.text_on_accent : R.color.text_primary));

        tile.addView(iconBox);
        tile.addView(label);

        tile.setOnClickListener(v -> {
            if (isCustomTile) {
                CategoryEditorSheet.show(this, null, newId -> {
                    categories = tripDao.getAllCategories();
                    if (newId > 0) {
                        selectedCategoryId = newId;
                    }
                    renderCategoryGrid();
                });
            } else {
                selectedCategoryId = cat.getId();
                renderCategoryGrid();
            }
        });
        return tile;
    }

    private void pickDateTime() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDateTimeMs);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar picked = Calendar.getInstance();
            picked.setTimeInMillis(selectedDateTimeMs);
            picked.set(Calendar.YEAR, year);
            picked.set(Calendar.MONTH, month);
            picked.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(this, (tView, hourOfDay, minute) -> {
                picked.set(Calendar.HOUR_OF_DAY, hourOfDay);
                picked.set(Calendar.MINUTE, minute);
                selectedDateTimeMs = picked.getTimeInMillis();
                renderDateTime();
            }, picked.get(Calendar.HOUR_OF_DAY), picked.get(Calendar.MINUTE), false).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void renderDateTime() {
        binding.tvDateTime.setText(DateUtils.formatDateTime(selectedDateTimeMs));
    }

    private void renderPaymentChips() {
        styleChip(binding.chipPayCash, Expense.PAY_CASH.equalsIgnoreCase(selectedPayment));
        styleChip(binding.chipPayUpi, Expense.PAY_UPI.equalsIgnoreCase(selectedPayment));
        styleChip(binding.chipPayCard, Expense.PAY_CARD.equalsIgnoreCase(selectedPayment));
    }

    private void renderGroupSection() {
        if (!trip.isGroup()) {
            binding.cardGroupSplit.setVisibility(View.GONE);
            return;
        }
        binding.cardGroupSplit.setVisibility(View.VISIBLE);

        binding.layoutPayerChips.removeAllViews();
        for (Member m : members) {
            TextView chip = buildMemberChip(m.getName(), m.getId() == selectedPayerId);
            chip.setOnClickListener(v -> {
                selectedPayerId = m.getId();
                if (Expense.SPLIT_PERSONAL.equals(selectedSplitType)) {
                    selectedParticipantIds.clear();
                    selectedParticipantIds.add(selectedPayerId);
                }
                renderGroupSection();
            });
            binding.layoutPayerChips.addView(chip);
        }

        binding.layoutParticipantChips.removeAllViews();
        for (Member m : members) {
            boolean isJoined = selectedParticipantIds.contains(m.getId());
            TextView chip = buildMemberChip(m.getName(), isJoined);
            chip.setOnClickListener(v -> {
                if (Expense.SPLIT_PERSONAL.equals(selectedSplitType)) {
                    selectedParticipantIds.clear();
                    selectedParticipantIds.add(m.getId());
                } else {
                    if (isJoined && selectedParticipantIds.size() > 1) {
                        selectedParticipantIds.remove(m.getId());
                    } else {
                        selectedParticipantIds.add(m.getId());
                    }
                }
                renderGroupSection();
            });
            binding.layoutParticipantChips.addView(chip);
        }

        boolean isPersonalSplit = Expense.SPLIT_PERSONAL.equals(selectedSplitType);
        styleChip(binding.chipSplitEqual, !isPersonalSplit);
        styleChip(binding.chipSplitPersonal, isPersonalSplit);
        updateSplitPreview();
    }

    private void updateSplitPreview() {
        if (!trip.isGroup()) return;
        long paise = MoneyUtils.parseToPaise(binding.etAmount.getText().toString());
        int count = Math.max(1, selectedParticipantIds.size());
        if (Expense.SPLIT_PERSONAL.equals(selectedSplitType)) {
            binding.tvSplitPreview.setText("Personal expense (1 participant · Custom split coming on Day 13)");
        } else if (paise > 0) {
            long each = paise / count;
            binding.tvSplitPreview.setText("Equal split among " + count + " members · ~" + MoneyUtils.format(each) + " each");
        } else {
            binding.tvSplitPreview.setText("Equal split among " + count + " members (Custom split coming on Day 13)");
        }
    }

    private TextView buildMemberChip(String name, boolean selected) {
        TextView chip = new TextView(this);
        chip.setText(name);
        chip.setTextSize(13f);
        chip.setGravity(Gravity.CENTER);
        chip.setBackgroundResource(R.drawable.bg_chip_selector);
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.text_on_accent : R.color.text_primary));
        chip.setPadding(dp(16), 0, dp(16), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        lp.setMarginEnd(dp(8));
        chip.setLayoutParams(lp);
        return chip;
    }

    private void attemptSave() {
        long paise = MoneyUtils.parseToPaise(binding.etAmount.getText().toString());
        if (paise <= 0) {
            binding.tvAmountError.setText("Enter an amount greater than ₹0");
            binding.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }
        if (paise > 999_999_999L) {
            binding.tvAmountError.setText("Maximum 7 digits allowed");
            binding.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }

        long tripStart = DateUtils.startOfDay(trip.getStartDate());
        long tripEnd = DateUtils.endOfDay(trip.getEndDate());
        if (selectedDateTimeMs < tripStart || selectedDateTimeMs > tripEnd) {
            new AlertDialog.Builder(this)
                    .setTitle("Date outside trip dates")
                    .setMessage("This expense date (" + DateUtils.formatDate(selectedDateTimeMs)
                            + ") is outside the trip dates. Save anyway?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Save anyway", (d, w) -> saveToDb(paise))
                    .show();
        } else {
            saveToDb(paise);
        }
    }

    private void saveToDb(long paise) {
        Expense exp = existingExpense != null ? existingExpense : new Expense();
        exp.setTripId(tripId);
        exp.setCategoryId(selectedCategoryId);
        exp.setAmountPaise(paise);
        exp.setDateTime(selectedDateTimeMs);
        exp.setPlace(binding.etPlace.getText().toString().trim());
        exp.setNotes(binding.etNotes.getText().toString().trim());
        exp.setPaymentMethod(selectedPayment);

        List<ExpenseDao.ParticipantShare> shares = new ArrayList<>();
        if (trip.isGroup()) {
            exp.setPayerMemberId(selectedPayerId);
            exp.setSplitType(selectedSplitType);
            List<Long> partList = new ArrayList<>(selectedParticipantIds);
            shares = ExpenseDao.buildEqualShares(paise, partList);
        } else {
            exp.setPayerMemberId(0L);
            exp.setSplitType(Expense.SPLIT_PERSONAL);
        }

        if (existingExpense != null) {
            expenseDao.updateExpense(exp, shares);
            Toast.makeText(this, "Expense updated", Toast.LENGTH_SHORT).show();
        } else {
            exp.setReviewStatus(Expense.REVIEW_PENDING);
            expenseDao.insertExpense(exp, shares);
            Toast.makeText(this, "Expense saved", Toast.LENGTH_SHORT).show();
        }
        setResult(RESULT_OK);
        finish();
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}