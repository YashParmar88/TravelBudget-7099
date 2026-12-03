package com.travelbudget.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.MainActivity;
import com.travelbudget.app.R;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityOnboardingBinding;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - 3-Step Offline Onboarding Walkthrough
 * @author Yash Parmar
 */
public class OnboardingActivity extends AppCompatActivity {

    private ActivityOnboardingBinding binding;
    private TripDao tripDao;
    private int currentPage = 0;

    private final int[] icons = {
            R.drawable.ic_wallet,
            R.drawable.ic_group,
            R.drawable.ic_doc
    };

    private final String[] titles = {
            "Every rupee, on record",
            "Split it fairly",
            "Settle and share"
    };

    private final String[] descriptions = {
            "Log petrol, food, hotels and tolls in seconds, with bill photos.",
            "Pick who paid and who joined. Custom shares, no rough averages.",
            "See who owes whom, then share a clean PDF report."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootOnboarding, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        renderSlide();

        binding.btnSkip.setOnClickListener(v -> finishOnboarding());

        binding.btnNext.setOnClickListener(v -> {
            if (currentPage < 2) {
                currentPage++;
                renderSlide();
            } else {
                finishOnboarding();
            }
        });
    }

    private void renderSlide() {
        binding.tvStepCount.setText((currentPage + 1) + " of 3");
        binding.ivSlideIcon.setImageResource(icons[currentPage]);
        binding.tvSlideTitle.setText(titles[currentPage]);
        binding.tvSlideDesc.setText(descriptions[currentPage]);

        binding.dot1.setSelected(currentPage == 0);
        binding.dot2.setSelected(currentPage == 1);
        binding.dot3.setSelected(currentPage == 2);

        binding.btnNext.setText(currentPage == 2 ? "Get started" : "Next");
    }

    private void finishOnboarding() {
        SecurityUtils.setOnboardingDone(tripDao);
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}