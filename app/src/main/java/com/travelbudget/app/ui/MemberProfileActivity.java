package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityMemberProfileBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Member Profile (Paid / Shared / Personal + Safe Edit/Remove)
 * @author Yash Parmar
 */
public class MemberProfileActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";
    public static final String EXTRA_MEMBER_ID = "extra_member_id";

    private static final int TAB_PAID = 0;
    private static final int TAB_SHARED = 1;
    private static final int TAB_PERSONAL = 2;

    private static final String[] COLORS = {
            "#1E3A8A", "#0D9488", "#EA580C", "#7C3AED", "#2563EB", "#DC2626"
    };

    private ActivityMemberProfileBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;
    private ExpenseAdapter adapter;

    private long tripId;
    private long memberId;
    private Member currentMember;
    private Trip trip;
    private int activeTab = TAB_PAID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityMemberProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootMemberProfile, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        tripDao = new TripDao(this);
        expenseDao = new ExpenseDao(this);

        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        memberId = getIntent().getLongExtra(EXTRA_MEMBER_ID, -1L);
        if (tripId <= 0 || memberId <= 0) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnEditMemberTop.setOnClickListener(v -> {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(this, "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                return;
            }
            showEditMemberSheet();
        });

        adapter = new ExpenseAdapter(expense -> {
            Intent intent = new Intent(this, ExpenseDetailActivity.class);
            intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, expense.getId());
            startActivity(intent);
        });
        binding.rvProfileExpenses.setLayoutManager(new LinearLayoutManager(this));
        binding.rvProfileExpenses.setAdapter(adapter);

        binding.chipProfPaid.setOnClickListener(v -> { activeTab = TAB_PAID; loadProfile(); });
        binding.chipProfShared.setOnClickListener(v -> { activeTab = TAB_SHARED; loadProfile(); });
        binding.chipProfPersonal.setOnClickListener(v -> { activeTab = TAB_PERSONAL; loadProfile(); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        trip = tripDao.getTripById(tripId);
        List<Member> summaries = expenseDao.getMemberSummariesForTrip(tripId);
        currentMember = null;
        for (Member m : summaries) {
            if (m.getId() == memberId) {
                currentMember = m;
                break;
            }
        }
        if (currentMember == null) {
            finish();
            return;
        }

        binding.tvProfileAvatar.setText(currentMember.getInitial());
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(ContextCompat.getColor(this, R.color.accent));
        binding.tvProfileAvatar.setBackground(circle);

        binding.tvProfileName.setText(currentMember.getName());
        long net = currentMember.getNetPaise();
        if (net > 0) {
            binding.tvProfileNetStatus.setText("Gets back " + MoneyUtils.formatSigned(net));
        } else if (net < 0) {
            binding.tvProfileNetStatus.setText("Owes " + MoneyUtils.format(Math.abs(net)));
        } else {
            binding.tvProfileNetStatus.setText("All settled · ₹0");
        }

        binding.tvProfilePaid.setText(MoneyUtils.format(currentMember.getPaidPaise()));
        binding.tvProfileShare.setText(MoneyUtils.format(currentMember.getSharePaise()));

        styleChip(binding.chipProfPaid, activeTab == TAB_PAID);
        styleChip(binding.chipProfShared, activeTab == TAB_SHARED);
        styleChip(binding.chipProfPersonal, activeTab == TAB_PERSONAL);

        List<Expense> expenses;
        if (activeTab == TAB_PAID) {
            expenses = expenseDao.getExpensesPaidByMember(tripId, memberId);
        } else if (activeTab == TAB_SHARED) {
            expenses = expenseDao.getExpensesByMemberParticipation(tripId, memberId, false);
        } else {
            expenses = expenseDao.getExpensesByMemberParticipation(tripId, memberId, true);
        }

        if (expenses.isEmpty()) {
            binding.tvProfileEmpty.setVisibility(View.VISIBLE);
            binding.rvProfileExpenses.setVisibility(View.GONE);
        } else {
            binding.tvProfileEmpty.setVisibility(View.GONE);
            binding.rvProfileExpenses.setVisibility(View.VISIBLE);
            adapter.submitList(expenses);
        }
    }

    private void showEditMemberSheet() {
        if (currentMember == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView heading = new TextView(this);
        heading.setText("Edit member");
        heading.setTextSize(19f);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        root.addView(heading);

        EditText etName = new EditText(this);
        etName.setText(currentMember.getName());
        etName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        etName.setBackgroundResource(R.drawable.bg_input);
        etName.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        lp.topMargin = dp(14);
        etName.setLayoutParams(lp);
        root.addView(etName);

        final String[] pickedColor = {currentMember.getColor()};
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = dp(14);
        colorRow.setLayoutParams(cLp);
        root.addView(colorRow);

        Runnable[] renderColors = new Runnable[1];
        renderColors[0] = () -> {
            colorRow.removeAllViews();
            for (String hex : COLORS) {
                View dot = new View(this);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(34), dp(34));
                dlp.setMarginEnd(dp(10));
                dot.setLayoutParams(dlp);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(Color.parseColor(hex));
                if (hex.equalsIgnoreCase(pickedColor[0])) {
                    gd.setStroke(dp(3), ContextCompat.getColor(this, R.color.accent));
                }
                dot.setBackground(gd);
                dot.setOnClickListener(v -> {
                    pickedColor[0] = hex;
                    renderColors[0].run();
                });
                colorRow.addView(dot);
            }
        };
        renderColors[0].run();

        boolean hasExpenses = tripDao.memberHasExpenses(memberId);
        if (hasExpenses) {
            TextView warn = new TextView(this);
            warn.setText("A member with expenses cannot be removed.");
            warn.setTextColor(ContextCompat.getColor(this, R.color.warning_light));
            warn.setBackgroundResource(R.drawable.bg_warning_banner);
            warn.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wLp.topMargin = dp(12);
            warn.setLayoutParams(wLp);
            root.addView(warn);
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(18);
        btnRow.setLayoutParams(rowLp);

        MaterialButton btnRemove = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnRemove.setText("Remove");
        btnRemove.setTextColor(ContextCompat.getColor(this, R.color.danger));
        btnRemove.setCornerRadius(dp(14));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        rlp.setMarginEnd(dp(8));
        btnRemove.setLayoutParams(rlp);
        btnRemove.setOnClickListener(v -> {
            if (hasExpenses) {
                Toast.makeText(this, "A member with expenses cannot be removed.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (tripDao.getMembersByTrip(tripId).size() <= 2) {
                Toast.makeText(this, "Group trip needs at least 2 members.", Toast.LENGTH_SHORT).show();
                return;
            }
            tripDao.deleteSingleMember(memberId);
            Toast.makeText(this, "Member removed", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
            finish();
        });
        btnRow.addView(btnRemove);

        MaterialButton btnSave = new MaterialButton(this);
        btnSave.setText("Save");
        btnSave.setTextColor(ContextCompat.getColor(this, R.color.white));
        btnSave.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary));
        btnSave.setCornerRadius(dp(14));
        btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        btnSave.setOnClickListener(v -> {
            String newName = etName.getText().toString().trim();
            if (newName.isEmpty()) {
                etName.setError("Name required");
                return;
            }
            if (tripDao.memberNameExists(tripId, newName, memberId)) {
                etName.setError("Duplicate member name");
                return;
            }
            currentMember.setName(newName);
            currentMember.setColor(pickedColor[0]);
            tripDao.updateSingleMember(currentMember);
            Toast.makeText(this, "Member updated", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
            loadProfile();
        });
        btnRow.addView(btnSave);

        root.addView(btnRow);
        sheet.setContentView(root);
        sheet.show();
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}