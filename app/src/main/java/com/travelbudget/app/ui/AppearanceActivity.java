package com.travelbudget.app.ui;

import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.R;
import com.travelbudget.app.TravelBudgetApp;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityAppearanceBinding;

/**
 * TravelBudget - Live Theme Mode & Text Size Preferences
 * @author Yash Parmar
 */
public class AppearanceActivity extends AppCompatActivity {

    private ActivityAppearanceBinding binding;
    private TripDao tripDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        EdgeToEdge.enable(
                this,
                isNight ? SystemBarStyle.dark(Color.TRANSPARENT) : SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                isNight ? SystemBarStyle.dark(Color.TRANSPARENT) : SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        );
        binding = ActivityAppearanceBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAppearance, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        binding.btnBack.setOnClickListener(v -> finish());

        String currentMode = tripDao.getSetting("theme_mode", "dark");
        if ("light".equals(currentMode)) binding.rbThemeLight.setChecked(true);
        else if ("system".equals(currentMode)) binding.rbThemeSystem.setChecked(true);
        else binding.rbThemeDark.setChecked(true);

        binding.rgThemeMode.setOnCheckedChangeListener((group, checkedId) -> {
            String mode = "dark";
            if (checkedId == R.id.rbThemeLight) mode = "light";
            else if (checkedId == R.id.rbThemeSystem) mode = "system";
            tripDao.setSetting("theme_mode", mode);
            TravelBudgetApp.applySavedTheme(tripDao);
            Toast.makeText(this, "Theme: " + mode, Toast.LENGTH_SHORT).show();
        });

        binding.chipTextSmall.setOnClickListener(v -> saveTextSize("small"));
        binding.chipTextMedium.setOnClickListener(v -> saveTextSize("medium"));
        binding.chipTextLarge.setOnClickListener(v -> saveTextSize("large"));

        renderTextSizeChips();
    }

    private void saveTextSize(String size) {
        tripDao.setSetting("text_size", size);
        Toast.makeText(this, "Text size: " + size, Toast.LENGTH_SHORT).show();
        recreate();
    }

    private void renderTextSizeChips() {
        String size = tripDao.getSetting("text_size", "medium");
        styleChip(binding.chipTextSmall, "small".equals(size));
        styleChip(binding.chipTextMedium, "medium".equals(size));
        styleChip(binding.chipTextLarge, "large".equals(size));
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(
                this, selected ? R.color.text_on_accent : R.color.text_primary));
    }
}