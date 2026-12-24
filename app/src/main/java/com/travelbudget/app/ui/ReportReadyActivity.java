package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.databinding.ActivityReportReadyBinding;
import com.travelbudget.app.utils.PdfReportGenerator;

import java.util.Locale;

/**
 * TravelBudget - Report Ready Screen (Open / Share / WhatsApp)
 * @author Yash Parmar
 */
public class ReportReadyActivity extends AppCompatActivity {

    public static final String EXTRA_FILE_NAME = "extra_file_name";
    public static final String EXTRA_FILE_PATH = "extra_file_path";
    public static final String EXTRA_FILE_SIZE = "extra_file_size";
    public static final String EXTRA_IN_DOCS = "extra_in_docs";

    private ActivityReportReadyBinding binding;
    private String filePath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityReportReadyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootReportReady, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        String fileName = getIntent().getStringExtra(EXTRA_FILE_NAME);
        filePath = getIntent().getStringExtra(EXTRA_FILE_PATH);
        long sizeBytes = getIntent().getLongExtra(EXTRA_FILE_SIZE, 0L);
        boolean inDocs = getIntent().getBooleanExtra(EXTRA_IN_DOCS, true);

        if (filePath == null) {
            finish();
            return;
        }

        String sizeStr = sizeBytes >= 1024 * 1024
                ? String.format(Locale.ENGLISH, "%.1f MB", sizeBytes / (1024f * 1024f))
                : Math.max(1, sizeBytes / 1024) + " KB";

        binding.tvReportFileMeta.setText(fileName + " · " + sizeStr);
        binding.tvReportSavedLocation.setText(inDocs ? "Saved in Documents/TravelBudget" : "Saved on device");

        binding.btnOpenPdf.setOnClickListener(v -> PdfReportGenerator.openPdf(this, filePath));
        binding.btnSharePdf.setOnClickListener(v -> PdfReportGenerator.sharePdf(this, filePath, false));
        binding.btnShareWhatsApp.setOnClickListener(v -> PdfReportGenerator.sharePdf(this, filePath, true));
        binding.btnBackToTrip.setOnClickListener(v -> finish());
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}