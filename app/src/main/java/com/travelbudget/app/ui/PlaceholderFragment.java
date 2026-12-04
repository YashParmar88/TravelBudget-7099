package com.travelbudget.app.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.travelbudget.app.R;

/**
 * TravelBudget - Temporary Tab Placeholder until Days 7, 19, 23
 * @author Yash Parmar
 */
public class PlaceholderFragment extends Fragment {

    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_DESC = "arg_desc";

    public static PlaceholderFragment newInstance(String title, String desc) {
        PlaceholderFragment f = new PlaceholderFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putString(ARG_DESC, desc);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        String title = getArguments() != null ? getArguments().getString(ARG_TITLE, "") : "";
        String desc = getArguments() != null ? getArguments().getString(ARG_DESC, "") : "";

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_dark));
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad * 4);

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(title);
        tvTitle.setTextSize(22f);
        tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        tvTitle.setGravity(Gravity.CENTER);

        TextView tvDesc = new TextView(requireContext());
        tvDesc.setText(desc);
        tvDesc.setTextSize(14f);
        tvDesc.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        tvDesc.setGravity(Gravity.CENTER);
        tvDesc.setPadding(0, pad / 2, 0, 0);

        root.addView(tvTitle);
        root.addView(tvDesc);
        return root;
    }
}