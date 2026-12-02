package com.travelbudget.app;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityMainBinding;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.util.List;

/**
 * TravelBudget - Day 4 Verification Activity
 * @author Yash Parmar
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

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

        TripDao tripDao = new TripDao(this);
        List<Category> categories = tripDao.getAllCategories();
        String devName = tripDao.getSetting("developer_name", BuildConfig.DEVELOPER_NAME);

        String sampleMoney = MoneyUtils.format(12458000L);        // ₹1,24,580
        String sampleNet = MoneyUtils.formatSigned(792500L);      // +₹7,925
        long samplePaise = MoneyUtils.parseToPaise("850.50");     // 85050
        String todayStr = DateUtils.formatDateTime(System.currentTimeMillis());

        String summary = sampleMoney + " | " + sampleNet + " | " + todayStr;
        Log.d("TravelBudgetTest", summary + " | paise=" + samplePaise
                + " | cats=" + categories.size() + " | dev=" + devName);

        binding.etSampleInput.setText(summary);
        binding.btnPrimaryTest.setText("DB OK (" + categories.size() + " cats)");

        binding.btnPrimaryTest.setOnClickListener(v ->
                Toast.makeText(this,
                        "Cats: " + categories.size() + " · Dev: " + devName,
                        Toast.LENGTH_SHORT).show()
        );

        binding.btnOutlinedTest.setOnClickListener(v ->
                binding.etSampleInput.setText("")
        );
    }
}