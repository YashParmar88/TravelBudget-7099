package com.travelbudget.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityMainBinding;
import com.travelbudget.app.ui.AppLockActivity;
import com.travelbudget.app.ui.SetPinActivity;
import com.travelbudget.app.utils.SecurityUtils;

/**
 * TravelBudget - Temporary Test Shell until Day 6 Dashboard
 * @author Yash Parmar
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private TripDao tripDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);

        binding.btnPrimaryTest.setText("Set / Change PIN");
        binding.btnOutlinedTest.setText("Test App Lock");

        binding.btnPrimaryTest.setOnClickListener(v ->
                startActivity(new Intent(this, SetPinActivity.class))
        );

        binding.btnOutlinedTest.setOnClickListener(v -> {
            if (SecurityUtils.isAppLockEnabled(tripDao)) {
                Intent intent = new Intent(this, AppLockActivity.class);
                intent.putExtra(AppLockActivity.EXTRA_UNLOCK_ONLY, true);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Pehle 'Set / Change PIN' se PIN banao!", Toast.LENGTH_SHORT).show();
            }
        });
    }
}