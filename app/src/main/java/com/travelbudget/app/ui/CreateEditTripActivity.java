package com.travelbudget.app.ui;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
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

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityCreateEditTripBinding;
import com.travelbudget.app.databinding.ItemMemberFormBinding;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * TravelBudget - Create & Edit Trip (Personal / Group)
 * @author Yash Parmar
 */
public class CreateEditTripActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";
    public static final String EXTRA_TRIP_TYPE = "extra_trip_type";

    private static final String[] COVER_COLORS = {
            "#1E3A8A", "#2563EB", "#0D9488", "#EA580C", "#7C3AED"
    };
    private static final String[] MEMBER_COLORS = {
            "#1E3A8A", "#0D9488", "#EA580C", "#7C3AED", "#2563EB", "#DC2626"
    };

    private ActivityCreateEditTripBinding binding;
    private TripDao tripDao;

    private long editTripId = -1L;
    private Trip existingTrip = null;
    private String tripType = Trip.TYPE_PERSONAL;
    private String budgetType = Trip.BUDGET_TOTAL;
    private String selectedCoverColor = COVER_COLORS[1];

    private long startDateMs;
    private long endDateMs;

    private final List<Member> members = new ArrayList<>();
    private final List<Long> deletedMemberIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityCreateEditTripBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootCreateTrip, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);

        long now = DateUtils.startOfDay(System.currentTimeMillis());
        startDateMs = now;
        endDateMs = DateUtils.startOfDay(now + (2L * 24L * 60L * 60L * 1000L));

        editTripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        String extraType = getIntent().getStringExtra(EXTRA_TRIP_TYPE);
        if (Trip.TYPE_GROUP.equalsIgnoreCase(extraType)) {
            tripType = Trip.TYPE_GROUP;
        }

        if (editTripId > 0) {
            loadExistingTrip();
        }

        setupListeners();
        renderCoverColors();
        updateDateDisplay();
        updateModeUi();
        renderMembersList();
    }

    private void loadExistingTrip() {
        existingTrip = tripDao.getTripById(editTripId);
        if (existingTrip == null) {
            finish();
            return;
        }
        tripType = existingTrip.getType();
        budgetType = existingTrip.getBudgetType();
        selectedCoverColor = existingTrip.getCoverColor();
        startDateMs = existingTrip.getStartDate();
        endDateMs = existingTrip.getEndDate();

        binding.etTripName.setText(existingTrip.getName());
        binding.etDestination.setText(existingTrip.getDestination());
        binding.etBudgetAmount.setText(MoneyUtils.paiseToInputString(existingTrip.getBudgetAmount()));

        if (existingTrip.isGroup()) {
            members.addAll(tripDao.getMembersByTrip(editTripId));
        }

        binding.tvScreenTitle.setText("Edit trip");
        binding.layoutTypeToggle.setVisibility(View.GONE);
        binding.btnDeleteTrip.setVisibility(View.VISIBLE);
        binding.btnCancelEdit.setVisibility(View.VISIBLE);
        binding.btnSaveTrip.setText("Save changes");
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnCancelEdit.setOnClickListener(v -> finish());

        binding.chipTypePersonal.setOnClickListener(v -> {
            tripType = Trip.TYPE_PERSONAL;
            budgetType = Trip.BUDGET_TOTAL;
            updateModeUi();
        });

        binding.chipTypeGroup.setOnClickListener(v -> {
            tripType = Trip.TYPE_GROUP;
            updateModeUi();
        });

        binding.chipBudgetTotal.setOnClickListener(v -> {
            budgetType = Trip.BUDGET_TOTAL;
            updateModeUi();
        });

        binding.chipBudgetPerPerson.setOnClickListener(v -> {
            budgetType = Trip.BUDGET_PER_PERSON;
            updateModeUi();
        });

        binding.tvStartDate.setOnClickListener(v -> pickDate(true));
        binding.tvEndDate.setOnClickListener(v -> pickDate(false));

        binding.etBudgetAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateBudgetHelper();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnAddMember.setOnClickListener(v -> showMemberDialog(-1));
        binding.btnSaveTrip.setOnClickListener(v -> attemptSave());

        binding.btnDeleteTrip.setOnClickListener(v -> {
            if (existingTrip == null) return;
            new AlertDialog.Builder(this)
                    .setTitle("Delete this trip?")
                    .setMessage("All expenses, bills and settlements will be removed.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        tripDao.deleteTrip(editTripId);
                        Toast.makeText(this, "Trip deleted", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    })
                    .show();
        });
    }

    private void pickDate(boolean isStart) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(isStart ? startDateMs : endDateMs);
        DatePickerDialog dlg = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth, 0, 0, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    if (isStart) {
                        startDateMs = DateUtils.startOfDay(picked.getTimeInMillis());
                    } else {
                        endDateMs = DateUtils.startOfDay(picked.getTimeInMillis());
                    }
                    updateDateDisplay();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dlg.show();
    }

    private void updateDateDisplay() {
        binding.tvStartDate.setText(DateUtils.formatDate(startDateMs));
        binding.tvEndDate.setText(DateUtils.formatDate(endDateMs));

        if (endDateMs < startDateMs) {
            binding.tvDuration.setVisibility(View.GONE);
            binding.tvDateError.setText("End date cannot be before start date");
            binding.tvDateError.setVisibility(View.VISIBLE);
        } else {
            binding.tvDateError.setVisibility(View.GONE);
            binding.tvDuration.setVisibility(View.VISIBLE);
            int days = DateUtils.getTripDurationDays(startDateMs, endDateMs);
            binding.tvDuration.setText("Duration: " + days + (days == 1 ? " day" : " days"));
        }
    }

    private void updateModeUi() {
        boolean isGroup = Trip.TYPE_GROUP.equals(tripType);

        styleChip(binding.chipTypePersonal, !isGroup);
        styleChip(binding.chipTypeGroup, isGroup);

        if (editTripId <= 0) {
            binding.tvScreenTitle.setText(isGroup ? "New group trip" : "New trip");
            binding.btnSaveTrip.setText(isGroup ? "Create group trip" : "Create trip");
        }

        binding.layoutBudgetType.setVisibility(isGroup ? View.VISIBLE : View.GONE);
        binding.cardMembers.setVisibility(isGroup ? View.VISIBLE : View.GONE);

        boolean isPerPerson = isGroup && Trip.BUDGET_PER_PERSON.equals(budgetType);
        styleChip(binding.chipBudgetTotal, !isPerPerson);
        styleChip(binding.chipBudgetPerPerson, isPerPerson);

        binding.tvBudgetLabel.setText(isPerPerson ? "BUDGET PER PERSON" : "TOTAL TRIP BUDGET");
        updateBudgetHelper();
    }

    private void updateBudgetHelper() {
        boolean isGroup = Trip.TYPE_GROUP.equals(tripType);
        boolean isPerPerson = isGroup && Trip.BUDGET_PER_PERSON.equals(budgetType);
        if (!isPerPerson) {
            binding.tvBudgetHelper.setVisibility(View.GONE);
            return;
        }
        long perPerson = MoneyUtils.parseToPaise(binding.etBudgetAmount.getText().toString());
        int count = Math.max(1, members.size());
        if (perPerson > 0) {
            long total = perPerson * count;
            binding.tvBudgetHelper.setText("Total budget: " + MoneyUtils.format(total)
                    + " (" + count + " × " + MoneyUtils.format(perPerson) + ")");
            binding.tvBudgetHelper.setVisibility(View.VISIBLE);
        } else {
            binding.tvBudgetHelper.setVisibility(View.GONE);
        }
    }

    private void renderCoverColors() {
        binding.layoutCoverColors.removeAllViews();
        int size = dp(32);
        int margin = dp(8);
        for (String hex : COVER_COLORS) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginEnd(margin);
            dot.setLayoutParams(lp);

            boolean selected = hex.equalsIgnoreCase(selectedCoverColor);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(hex));
            if (selected) {
                gd.setStroke(dp(3), ContextCompat.getColor(this, R.color.accent));
            }
            dot.setBackground(gd);
            dot.setOnClickListener(v -> {
                selectedCoverColor = hex;
                renderCoverColors();
            });
            binding.layoutCoverColors.addView(dot);
        }
    }

    private void renderMembersList() {
        binding.tvMembersHeading.setText("Members (" + members.size() + ")");
        binding.layoutMembersList.removeAllViews();

        for (int i = 0; i < members.size(); i++) {
            final int index = i;
            Member m = members.get(i);
            ItemMemberFormBinding row = ItemMemberFormBinding.inflate(
                    getLayoutInflater(), binding.layoutMembersList, false);

            row.tvMemberAvatar.setText(m.getInitial());
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(Color.parseColor(m.getColor()));
            row.tvMemberAvatar.setBackground(circle);

            row.tvMemberName.setText(m.getName());
            row.tvMemberRole.setText(m.isOrganizer() ? "Organizer" : "Member");
            row.btnEditMember.setOnClickListener(v -> showMemberDialog(index));

            binding.layoutMembersList.addView(row.getRoot());
        }
        binding.tvMembersWarning.setVisibility(View.GONE);
        updateBudgetHelper();
    }

    private void showMemberDialog(final int editIndex) {
        boolean isEdit = editIndex >= 0;
        Member existing = isEdit ? members.get(editIndex) : null;

        BottomSheetDialog sheet = new BottomSheetDialog(this);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView heading = new TextView(this);
        heading.setText(isEdit ? "Edit member" : "Add member");
        heading.setTextSize(19f);
        heading.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(heading);

        EditText etName = new EditText(this);
        etName.setHint("Member name");
        etName.setHintTextColor(ContextCompat.getColor(this, R.color.text_muted));
        etName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        etName.setBackgroundResource(R.drawable.bg_input);
        etName.setPadding(dp(14), dp(12), dp(14), dp(12));
        if (existing != null) etName.setText(existing.getName());
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        nameLp.topMargin = dp(14);
        etName.setLayoutParams(nameLp);
        root.addView(etName);

        TextView colorLbl = new TextView(this);
        colorLbl.setText("COLOUR");
        colorLbl.setTextSize(11f);
        colorLbl.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        colorLbl.setPadding(0, dp(14), 0, dp(8));
        root.addView(colorLbl);

        final String[] pickedColor = {
                existing != null ? existing.getColor()
                        : MEMBER_COLORS[members.size() % MEMBER_COLORS.length]
        };

        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(colorRow);

        Runnable[] rebuildColors = new Runnable[1];
        rebuildColors[0] = () -> {
            colorRow.removeAllViews();
            for (String hex : MEMBER_COLORS) {
                View dot = new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMarginEnd(dp(10));
                dot.setLayoutParams(lp);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(Color.parseColor(hex));
                if (hex.equalsIgnoreCase(pickedColor[0])) {
                    gd.setStroke(dp(3), ContextCompat.getColor(this, R.color.accent));
                }
                dot.setBackground(gd);
                dot.setOnClickListener(v -> {
                    pickedColor[0] = hex;
                    rebuildColors[0].run();
                });
                colorRow.addView(dot);
            }
        };
        rebuildColors[0].run();

        CheckBox cbOrganizer = new CheckBox(this);
        cbOrganizer.setText("Trip Organizer");
        cbOrganizer.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        cbOrganizer.setChecked(existing != null ? existing.isOrganizer() : members.isEmpty());
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        cbLp.topMargin = dp(10);
        cbOrganizer.setLayoutParams(cbLp);
        root.addView(cbOrganizer);

        if (isEdit && existing.getId() > 0 && tripDao.memberHasExpenses(existing.getId())) {
            TextView warn = new TextView(this);
            warn.setText("A member with expenses cannot be removed.");
            warn.setTextColor(ContextCompat.getColor(this, R.color.warning_light));
            warn.setBackgroundResource(R.drawable.bg_warning_banner);
            warn.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wLp.topMargin = dp(8);
            warn.setLayoutParams(wLp);
            root.addView(warn);
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(16);
        btnRow.setLayoutParams(rowLp);

        if (isEdit) {
            MaterialButton btnRemove = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnRemove.setText("Remove");
            btnRemove.setTextColor(ContextCompat.getColor(this, R.color.danger));
            btnRemove.setCornerRadius(dp(14));
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
            rLp.setMarginEnd(dp(8));
            btnRemove.setLayoutParams(rLp);
            btnRemove.setOnClickListener(v -> {
                if (existing.getId() > 0 && tripDao.memberHasExpenses(existing.getId())) {
                    Toast.makeText(this, "Cannot remove member with expenses", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (existing.getId() > 0) {
                    deletedMemberIds.add(existing.getId());
                }
                members.remove(editIndex);
                renderMembersList();
                sheet.dismiss();
            });
            btnRow.addView(btnRemove);
        } else {
            MaterialButton btnCancel = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnCancel.setText("Cancel");
            btnCancel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            btnCancel.setCornerRadius(dp(14));
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
            cLp.setMarginEnd(dp(8));
            btnCancel.setLayoutParams(cLp);
            btnCancel.setOnClickListener(v -> sheet.dismiss());
            btnRow.addView(btnCancel);
        }

        MaterialButton btnSaveMember = new MaterialButton(this);
        btnSaveMember.setText("Save member");
        btnSaveMember.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary));
        btnSaveMember.setTextColor(ContextCompat.getColor(this, R.color.white));
        btnSaveMember.setCornerRadius(dp(14));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        btnSaveMember.setLayoutParams(sLp);
        btnSaveMember.setOnClickListener(v -> {
            String mName = etName.getText().toString().trim();
            if (mName.isEmpty()) {
                etName.setError("Name required");
                return;
            }
            for (int i = 0; i < members.size(); i++) {
                if (i != editIndex && members.get(i).getName().equalsIgnoreCase(mName)) {
                    etName.setError("Duplicate member name");
                    return;
                }
            }
            if (cbOrganizer.isChecked()) {
                for (Member m : members) m.setOrganizer(false);
            }
            if (isEdit) {
                existing.setName(mName);
                existing.setColor(pickedColor[0]);
                existing.setOrganizer(cbOrganizer.isChecked());
            } else {
                members.add(new Member(mName, pickedColor[0], cbOrganizer.isChecked()));
            }
            renderMembersList();
            sheet.dismiss();
        });
        btnRow.addView(btnSaveMember);

        root.addView(btnRow);
        sheet.setContentView(root);
        sheet.show();
    }

    private void attemptSave() {
        binding.tvNameError.setVisibility(View.GONE);
        binding.tvDestError.setVisibility(View.GONE);
        binding.tvDateError.setVisibility(View.GONE);
        binding.tvBudgetError.setVisibility(View.GONE);
        binding.tvMembersWarning.setVisibility(View.GONE);

        boolean valid = true;
        String name = binding.etTripName.getText().toString().trim();
        String dest = binding.etDestination.getText().toString().trim();
        long budgetPaise = MoneyUtils.parseToPaise(binding.etBudgetAmount.getText().toString());

        if (name.isEmpty()) {
            binding.tvNameError.setText("Trip name is required");
            binding.tvNameError.setVisibility(View.VISIBLE);
            valid = false;
        }
        if (dest.isEmpty()) {
            binding.tvDestError.setText("Destination is required");
            binding.tvDestError.setVisibility(View.VISIBLE);
            valid = false;
        }
        if (endDateMs < startDateMs) {
            binding.tvDateError.setText("End date cannot be before start date");
            binding.tvDateError.setVisibility(View.VISIBLE);
            valid = false;
        }
        if (budgetPaise <= 0) {
            binding.tvBudgetError.setText("Enter a budget greater than ₹0");
            binding.tvBudgetError.setVisibility(View.VISIBLE);
            valid = false;
        }

        boolean isGroup = Trip.TYPE_GROUP.equals(tripType);
        if (isGroup && members.size() < 2) {
            binding.tvMembersWarning.setVisibility(View.VISIBLE);
            valid = false;
        }

        if (!valid) return;

        if (existingTrip != null) {
            existingTrip.setName(name);
            existingTrip.setDestination(dest);
            existingTrip.setStartDate(startDateMs);
            existingTrip.setEndDate(endDateMs);
            existingTrip.setBudgetType(budgetType);
            existingTrip.setBudgetAmount(budgetPaise);
            existingTrip.setCoverColor(selectedCoverColor);
            tripDao.saveEditedTrip(existingTrip, members, deletedMemberIds);
            Toast.makeText(this, "Trip updated", Toast.LENGTH_SHORT).show();
        } else {
            Trip trip = new Trip();
            trip.setName(name);
            trip.setDestination(dest);
            trip.setType(tripType);
            trip.setStartDate(startDateMs);
            trip.setEndDate(endDateMs);
            trip.setBudgetType(budgetType);
            trip.setBudgetAmount(budgetPaise);
            trip.setCoverColor(selectedCoverColor);
            trip.setStatus(Trip.STATUS_ACTIVE);
            trip.setCreatedAt(System.currentTimeMillis());

            tripDao.insertTrip(trip, isGroup ? members : null);
            Toast.makeText(this, "Trip created", Toast.LENGTH_SHORT).show();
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