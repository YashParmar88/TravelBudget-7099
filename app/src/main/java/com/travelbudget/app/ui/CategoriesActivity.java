package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.travelbudget.app.adapters.CategoryAdapter;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityCategoriesBinding;
import com.travelbudget.app.utils.CategoryEditorSheet;

/**
 * TravelBudget - Manage Default & Custom Categories
 * @author Yash Parmar
 */
public class CategoriesActivity extends AppCompatActivity {

    private ActivityCategoriesBinding binding;
    private TripDao tripDao;
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityCategoriesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootCategories, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        tripDao = new TripDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new CategoryAdapter(category ->
                CategoryEditorSheet.show(this, category, id -> loadCategories())
        );

        binding.rvCategories.setLayoutManager(new LinearLayoutManager(this));
        binding.rvCategories.setAdapter(adapter);

        binding.btnAddCategoryTop.setOnClickListener(v ->
                CategoryEditorSheet.show(this, null, id -> loadCategories())
        );
        binding.btnAddCategoryBottom.setOnClickListener(v ->
                CategoryEditorSheet.show(this, null, id -> loadCategories())
        );

        loadCategories();
    }

    private void loadCategories() {
        adapter.submitList(tripDao.getAllCategories());
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}