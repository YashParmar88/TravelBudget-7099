package com.travelbudget.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.ReceiptDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityReceiptViewerBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.ImageUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.io.File;

/**
 * TravelBudget - Full-Screen Pinch-to-Zoom Receipt Viewer (Replace / Remove)
 * @author Yash Parmar
 */
public class ReceiptViewerActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    private ActivityReceiptViewerBinding binding;
    private ExpenseDao expenseDao;
    private ReceiptDao receiptDao;
    private TripDao tripDao;

    private long expenseId;
    private Expense expense;
    private Trip trip;
    private Bitmap currentBitmap;
    private Uri cameraOutputUri;
    private String lastSource = "gallery";

    private final ActivityResultLauncher<String> camPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) launchCamera();
            });

    private final ActivityResultLauncher<Uri> takePicLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
                if (ok && cameraOutputUri != null) openCrop(cameraOutputUri);
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) openCrop(uri);
            });

    private final ActivityResultLauncher<Intent> cropLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), res -> {
                if (res.getResultCode() == RESULT_OK && res.getData() != null && expense != null) {
                    String tempPath = res.getData().getStringExtra(ReviewPhotoActivity.EXTRA_RESULT_PATH);
                    String finalPath = ImageUtils.saveFinalTripReceipt(
                            this, tempPath, expense.getTripId(), expenseId);
                    if (finalPath != null) {
                        receiptDao.attachReceipt(expenseId, finalPath);
                        Toast.makeText(this, "Bill photo updated", Toast.LENGTH_SHORT).show();
                        loadReceipt();
                    }
                } else if (res.getResultCode() == ReviewPhotoActivity.RESULT_RETAKE) {
                    if ("camera".equals(lastSource)) checkCameraAndLaunch();
                    else pickGalleryLauncher.launch("image/*");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        binding = ActivityReceiptViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootReceiptViewer, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        expenseDao = new ExpenseDao(this);
        receiptDao = new ReceiptDao(this);
        tripDao = new TripDao(this);

        expenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1L);
        if (expenseId <= 0) {
            finish();
            return;
        }

        binding.btnCloseViewer.setOnClickListener(v -> finish());
        binding.btnReplaceReceipt.setOnClickListener(v -> showReplacePicker());
        binding.btnRemoveReceipt.setOnClickListener(v -> confirmRemove());

        loadReceipt();
    }

    private void loadReceipt() {
        expense = expenseDao.getExpenseById(expenseId);
        if (expense == null) {
            finish();
            return;
        }
        trip = tripDao.getTripById(expense.getTripId());
        boolean locked = trip != null && trip.isCompleted();
        binding.rowViewerActions.setVisibility(locked ? View.GONE : View.VISIBLE);

        String catShort = expense.getCategoryName() != null ? expense.getCategoryName().split(" ")[0] : "Bill";
        binding.tvViewerTitle.setText(catShort + " · " + MoneyUtils.format(expense.getAmountPaise()));
        binding.tvZoomHint.setText("Pinch to zoom · linked to " + expense.getCategoryName());

        String path = receiptDao.getReceiptPathForExpense(expenseId);
        if (path == null || !new File(path).exists()) {
            Toast.makeText(this, "Receipt image not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (currentBitmap != null && !currentBitmap.isRecycled()) {
            currentBitmap.recycle();
        }
        currentBitmap = BitmapFactory.decodeFile(path);
        binding.zoomReceiptView.setImageBitmap(currentBitmap);
    }

    private void showReplacePicker() {
        String[] options = {"Take photo (Camera)", "Choose from gallery"};
        new AlertDialog.Builder(this)
                .setTitle("Replace bill photo")
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        lastSource = "camera";
                        checkCameraAndLaunch();
                    } else {
                        lastSource = "gallery";
                        pickGalleryLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void checkCameraAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            camPermLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        File f = new File(getCacheDir(), "cam_" + System.currentTimeMillis() + ".jpg");
        cameraOutputUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
        takePicLauncher.launch(cameraOutputUri);
    }

    private void openCrop(Uri uri) {
        Intent intent = new Intent(this, ReviewPhotoActivity.class);
        intent.putExtra(ReviewPhotoActivity.EXTRA_IMAGE_URI, uri.toString());
        cropLauncher.launch(intent);
    }

    private void confirmRemove() {
        new AlertDialog.Builder(this)
                .setTitle("Remove bill photo?")
                .setMessage("The photo will be deleted, but the expense record stays.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (d, w) -> {
                    receiptDao.removeReceipt(expenseId);
                    Toast.makeText(this, "Bill photo removed", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        if (currentBitmap != null && !currentBitmap.isRecycled()) {
            currentBitmap.recycle();
        }
        super.onDestroy();
    }
}