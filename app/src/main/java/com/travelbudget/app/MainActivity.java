package com.travelbudget.app;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.DatabaseHelper;
import com.travelbudget.app.databinding.ActivityMainBinding;

/**
 * TravelBudget - Main Entry Test Activity
 * @author Yash Parmar
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private int categoryCount = 0;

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

        // SQLite database open & verify 11 default categories
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(this);
        categoryCount = dbHelper.getCategoryCount();
        Log.d("TravelBudgetDB", "SQLite ready! Default categories = " + categoryCount);

        binding.btnPrimaryTest.setText("Check DB (" + categoryCount + ")");

        binding.btnPrimaryTest.setOnClickListener(v ->
                Toast.makeText(this,
                        "SQLite Ready! Categories = " + categoryCount + " · Built by " + BuildConfig.DEVELOPER_NAME,
                        Toast.LENGTH_SHORT).show()
        );

        binding.btnOutlinedTest.setOnClickListener(v ->
                binding.etSampleInput.setText("")
        );
    }
}