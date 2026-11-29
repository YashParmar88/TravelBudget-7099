package com.travelbudget.app;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.databinding.ActivityMainBinding;

/**
 * TravelBudget - Main Entry Test Activity
 * @author Yash Parmar
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // ViewBinding se XML layout ko Java se jodna
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Status bar aur navigation bar ke neeche content na chhupe
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.btnPrimaryTest.setOnClickListener(v ->
                Toast.makeText(this,
                        "Navy Pro Ready · Built by " + BuildConfig.DEVELOPER_NAME,
                        Toast.LENGTH_SHORT).show()
        );

        binding.btnOutlinedTest.setOnClickListener(v ->
                binding.etSampleInput.setText("")
        );
    }
}