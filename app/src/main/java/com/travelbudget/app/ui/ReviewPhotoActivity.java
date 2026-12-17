package com.travelbudget.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.databinding.ActivityReviewPhotoBinding;
import com.travelbudget.app.utils.ImageUtils;

/**
 * TravelBudget - Crop & Preview Captured/Picked Bill Photo
 * @author Yash Parmar
 */
public class ReviewPhotoActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_URI = "extra_image_uri";
    public static final String EXTRA_RESULT_PATH = "extra_result_path";
    public static final int RESULT_RETAKE = 101;

    private ActivityReviewPhotoBinding binding;
    private Bitmap loadedBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityReviewPhotoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootReviewPhoto, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        String uriStr = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        if (uriStr == null) {
            finish();
            return;
        }

        loadedBitmap = ImageUtils.decodeSampledRotatedBitmap(
                this, Uri.parse(uriStr), ImageUtils.MAX_DIM);
        if (loadedBitmap == null) {
            Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.ivPreviewPhoto.setImageBitmap(loadedBitmap);

        binding.btnCloseReview.setOnClickListener(v -> finish());
        binding.btnRetake.setOnClickListener(v -> {
            setResult(RESULT_RETAKE);
            finish();
        });
        binding.btnUsePhoto.setOnClickListener(v -> cropAndReturn());
    }

    private void cropAndReturn() {
        if (loadedBitmap == null) return;
        RectF norm = binding.cropOverlay.getNormalizedRect();

        int bw = loadedBitmap.getWidth();
        int bh = loadedBitmap.getHeight();
        int left = Math.max(0, Math.min(bw - 1, Math.round(norm.left * bw)));
        int top = Math.max(0, Math.min(bh - 1, Math.round(norm.top * bh)));
        int width = Math.max(1, Math.min(bw - left, Math.round(norm.width() * bw)));
        int height = Math.max(1, Math.min(bh - top, Math.round(norm.height() * bh)));

        Bitmap cropped = Bitmap.createBitmap(loadedBitmap, left, top, width, height);
        String tempPath = ImageUtils.saveTempCropped(this, cropped);
        if (cropped != loadedBitmap && !cropped.isRecycled()) {
            cropped.recycle();
        }
        if (tempPath == null) {
            Toast.makeText(this, "Failed to save cropped photo", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent data = new Intent();
        data.putExtra(EXTRA_RESULT_PATH, tempPath);
        setResult(RESULT_OK, data);
        finish();
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        if (loadedBitmap != null && !loadedBitmap.isRecycled()) {
            loadedBitmap.recycle();
        }
        super.onDestroy();
    }
}