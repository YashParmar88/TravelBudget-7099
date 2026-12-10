package com.travelbudget.app.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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
import com.travelbudget.app.adapters.MemberSummaryAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripMembersBinding;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Group Members Tab (Paid, Share, Net, Shared vs Personal, Add Member)
 * @author Yash Parmar
 */
public class TripMembersFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";
    private static final String[] COLORS = {
            "#1E3A8A", "#0D9488", "#EA580C", "#7C3AED", "#2563EB", "#DC2626"
    };

    private FragmentTripMembersBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;
    private MemberSummaryAdapter adapter;
    private long tripId;
    private Trip trip;

    public static TripMembersFragment newInstance(long tripId) {
        TripMembersFragment f = new TripMembersFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripMembersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripDao = new TripDao(requireContext());
        expenseDao = new ExpenseDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        adapter = new MemberSummaryAdapter(member -> {
            Intent intent = new Intent(requireContext(), MemberProfileActivity.class);
            intent.putExtra(MemberProfileActivity.EXTRA_TRIP_ID, tripId);
            intent.putExtra(MemberProfileActivity.EXTRA_MEMBER_ID, member.getId());
            startActivity(intent);
        });

        binding.rvMembersSummary.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMembersSummary.setAdapter(adapter);

        binding.btnAddMemberTab.setOnClickListener(v -> {
            if (trip != null && trip.isCompleted()) {
                Toast.makeText(requireContext(), "Completed trip is locked.", Toast.LENGTH_SHORT).show();
                return;
            }
            showAddMemberSheet();
        });

        loadMembers();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMembers();
    }

    private void loadMembers() {
        if (binding == null || tripDao == null || tripId <= 0) return;
        trip = tripDao.getTripById(tripId);
        List<Member> members = expenseDao.getMemberSummariesForTrip(tripId);
        adapter.submitList(members);

        long[] totals = expenseDao.getSharedVsPersonalTotals(tripId);
        long shared = totals[0];
        long personal = totals[1];
        long sum = shared + personal;

        binding.tvSharedAmount.setText(MoneyUtils.format(shared));
        binding.tvPersonalAmount.setText(MoneyUtils.format(personal));
        binding.progressShared.setProgress(sum > 0 ? (int) Math.round((shared * 100.0) / sum) : 0);
        binding.progressPersonal.setProgress(sum > 0 ? (int) Math.round((personal * 100.0) / sum) : 0);
    }

    private void showAddMemberSheet() {
        Context ctx = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView heading = new TextView(ctx);
        heading.setText("Add member");
        heading.setTextSize(19f);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(heading);

        EditText etName = new EditText(ctx);
        etName.setHint("Member name");
        etName.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        etName.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etName.setBackgroundResource(R.drawable.bg_input);
        etName.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        lp.topMargin = dp(14);
        etName.setLayoutParams(lp);
        root.addView(etName);

        final String[] pickedColor = {COLORS[adapter.getItemCount() % COLORS.length]};
        LinearLayout colorRow = new LinearLayout(ctx);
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
                View dot = new View(ctx);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(34), dp(34));
                dlp.setMarginEnd(dp(10));
                dot.setLayoutParams(dlp);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(Color.parseColor(hex));
                if (hex.equalsIgnoreCase(pickedColor[0])) {
                    gd.setStroke(dp(3), ContextCompat.getColor(ctx, R.color.accent));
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

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(18);
        btnRow.setLayoutParams(rowLp);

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

        MaterialButton btnSave = new MaterialButton(ctx);
        btnSave.setText("Save member");
        btnSave.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnSave.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.primary));
        btnSave.setCornerRadius(dp(14));
        btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("Name required");
                return;
            }
            if (tripDao.memberNameExists(tripId, name, -1L)) {
                etName.setError("Member already exists");
                return;
            }
            tripDao.insertSingleMember(tripId, new Member(name, pickedColor[0], false));
            Toast.makeText(ctx, "Member added", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
            loadMembers();
            if (getActivity() instanceof TripDetailsActivity) {
                ((TripDetailsActivity) getActivity()).refreshHeaderFromChild();
            }
        });
        btnRow.addView(btnSave);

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