package com.travelbudget.app.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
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

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.ReceiptDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.ActivityAddEditExpenseBinding;
import com.travelbudget.app.model.Category;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.CategoryEditorSheet;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.ImageUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TravelBudget - Add & Edit Expense with Split Engine & Bill Photo Attachment
 * @author Yash Parmar
 */
public class AddEditExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_TRIP_ID = "extra_trip_id";
    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";
    public static final String EXTRA_DEFAULT_DATE_MS = "extra_default_date_ms";

    private ActivityAddEditExpenseBinding binding;
    private TripDao tripDao;
    private ExpenseDao expenseDao;
    private ReceiptDao receiptDao;

    private long tripId;
    private long editExpenseId = -1L;
    private Trip trip;
    private Expense existingExpense;

    private List<Category> categories = new ArrayList<>();
    private List<Member> members = new ArrayList<>();

    private long selectedCategoryId = -1L;
    private long selectedDateTimeMs;
    private String selectedPayment = Expense.PAY_UPI;
    private long selectedPayerId = 0L;
    private final Set<Long> selectedParticipantIds = new HashSet<>();
    private final Map<Long, Long> customSharePaiseMap = new HashMap<>();
    private String selectedSplitType = Expense.SPLIT_EQUAL;

    private Uri cameraOutputUri;
    private String lastSourceMode = "gallery";
    private String pendingReceiptPath = null;
    private boolean receiptRemoved = false;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraOutputUri != null) {
                    openReviewPhoto(cameraOutputUri);
                }
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    openReviewPhoto(uri);
                }
            });

    private final ActivityResultLauncher<Intent> reviewPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    pendingReceiptPath = result.getData().getStringExtra(ReviewPhotoActivity.EXTRA_RESULT_PATH);
                    receiptRemoved = false;
                    updateBillButtonState();
                } else if (result.getResultCode() == ReviewPhotoActivity.RESULT_RETAKE) {
                    if ("camera".equals(lastSourceMode)) {
                        checkCameraAndLaunch();
                    } else {
                        lastSourceMode = "gallery";
                        pickGalleryLauncher.launch("image/*");
                    }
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
        binding = ActivityAddEditExpenseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAddExpense, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tripDao = new TripDao(this);
        expenseDao = new ExpenseDao(this);
        receiptDao = new ReceiptDao(this);

        tripId = getIntent().getLongExtra(EXTRA_TRIP_ID, -1L);
        editExpenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1L);

        trip = tripDao.getTripById(tripId);
        if (trip == null) {
            finish();
            return;
        }

        categories = tripDao.getAllCategories();
        if (!categories.isEmpty()) {
            selectedCategoryId = categories.get(0).getId();
        }
        long defaultDate = getIntent().getLongExtra(EXTRA_DEFAULT_DATE_MS, 0L);
        selectedDateTimeMs = defaultDate > 0 ? defaultDate : System.currentTimeMillis();
        selectedPayment = tripDao.getSetting("last_payment_method", Expense.PAY_UPI);

        if (trip.isGroup()) {
            members = tripDao.getMembersByTrip(tripId);
            if (!members.isEmpty()) {
                selectedPayerId = members.get(0).getId();
                for (Member m : members) {
                    selectedParticipantIds.add(m.getId());
                }
            }
            selectedSplitType = Expense.SPLIT_EQUAL;
        } else {
            selectedSplitType = Expense.SPLIT_PERSONAL;
        }

        if (editExpenseId > 0) {
            loadExistingExpense();
        }

        setupClicks();
        renderCategoryGrid();
        renderDateTime();
        renderPaymentChips();
        renderGroupSection();
        updateBillButtonState();
    }

    private void loadExistingExpense() {
        existingExpense = expenseDao.getExpenseById(editExpenseId);
        if (existingExpense == null) {
            finish();
            return;
        }
        binding.tvScreenTitle.setText("Edit expense");
        binding.btnSaveExpense.setText("Save changes");
        binding.btnDeleteExpense.setVisibility(View.VISIBLE);

        binding.etAmount.setText(MoneyUtils.paiseToInputString(existingExpense.getAmountPaise()));
        selectedCategoryId = existingExpense.getCategoryId();
        selectedDateTimeMs = existingExpense.getDateTime();
        selectedPayment = existingExpense.getPaymentMethod();
        if (existingExpense.getPlace() != null) binding.etPlace.setText(existingExpense.getPlace());
        if (existingExpense.getNotes() != null) binding.etNotes.setText(existingExpense.getNotes());
        pendingReceiptPath = existingExpense.getReceiptPath();

        if (trip.isGroup()) {
            selectedPayerId = existingExpense.getPayerMemberId();
            selectedSplitType = existingExpense.getSplitType();
            selectedParticipantIds.clear();
            customSharePaiseMap.clear();
            List<ExpenseDao.ParticipantShare> shares = expenseDao.getParticipantShares(editExpenseId);
            for (ExpenseDao.ParticipantShare ps : shares) {
                selectedParticipantIds.add(ps.memberId);
                customSharePaiseMap.put(ps.memberId, ps.sharePaise);
            }
            if (selectedParticipantIds.isEmpty() && !members.isEmpty()) {
                selectedParticipantIds.add(members.get(0).getId());
            }
        }
    }

    private void setupClicks() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvDateTime.setOnClickListener(v -> pickDateTime());

        binding.chipPayCash.setOnClickListener(v -> { selectedPayment = Expense.PAY_CASH; renderPaymentChips(); });
        binding.chipPayUpi.setOnClickListener(v -> { selectedPayment = Expense.PAY_UPI; renderPaymentChips(); });
        binding.chipPayCard.setOnClickListener(v -> { selectedPayment = Expense.PAY_CARD; renderPaymentChips(); });

        binding.chipSplitEqual.setOnClickListener(v -> {
            selectedSplitType = Expense.SPLIT_EQUAL;
            if (selectedParticipantIds.isEmpty() && !members.isEmpty()) {
                for (Member m : members) selectedParticipantIds.add(m.getId());
            }
            renderGroupSection();
        });

        binding.chipSplitCustom.setOnClickListener(v -> {
            selectedSplitType = Expense.SPLIT_CUSTOM;
            if (selectedParticipantIds.isEmpty() && !members.isEmpty()) {
                for (Member m : members) selectedParticipantIds.add(m.getId());
            }
            seedCustomFromEqualIfEmpty();
            renderGroupSection();
        });

        binding.chipSplitPersonal.setOnClickListener(v -> {
            selectedSplitType = Expense.SPLIT_PERSONAL;
            selectedParticipantIds.clear();
            selectedParticipantIds.add(selectedPayerId);
            renderGroupSection();
        });

        binding.etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tvAmountError.setVisibility(View.GONE);
                if (Expense.SPLIT_CUSTOM.equals(selectedSplitType)) {
                    updateCustomRemaining();
                } else {
                    renderSplitRows();
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnBillPhoto.setOnClickListener(v -> showAttachBillSheet());
        binding.btnSaveExpense.setOnClickListener(v -> attemptSave());

        binding.btnDeleteExpense.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete this expense?")
                .setMessage("Shares and settlement will be recalculated.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    receiptDao.removeReceipt(editExpenseId);
                    expenseDao.deleteExpense(editExpenseId);
                    Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show());
    }

    private void showAttachBillSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        int pad = dp(18);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(24));

        TextView title = new TextView(this);
        title.setText("Attach bill");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        root.addView(title);

        root.addView(buildSheetOption("Take photo", "Open camera", R.color.primary, v -> {
            sheet.dismiss();
            lastSourceMode = "camera";
            checkCameraAndLaunch();
        }));

        root.addView(buildSheetOption("Choose from gallery", "Pick an image", R.color.palette_teal, v -> {
            sheet.dismiss();
            lastSourceMode = "gallery";
            pickGalleryLauncher.launch("image/*");
        }));

        if (pendingReceiptPath != null && !receiptRemoved) {
            root.addView(buildSheetOption("Remove photo", "Detach bill from expense", R.color.danger_dark, v -> {
                pendingReceiptPath = null;
                receiptRemoved = true;
                updateBillButtonState();
                sheet.dismiss();
            }));
        }

        MaterialButton btnCancel = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        btnCancel.setCornerRadius(dp(14));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        cLp.topMargin = dp(14);
        btnCancel.setLayoutParams(cLp);
        btnCancel.setOnClickListener(v -> sheet.dismiss());
        root.addView(btnCancel);

        sheet.setContentView(root);
        sheet.show();
    }

    private View buildSheetOption(String title, String sub, int colorRes, View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundResource(R.drawable.bg_card);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        row.setLayoutParams(lp);

        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextSize(15f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        t1.setTextColor(ContextCompat.getColor(this,
                colorRes == R.color.danger_dark ? R.color.danger : R.color.text_primary));

        TextView t2 = new TextView(this);
        t2.setText(sub);
        t2.setTextSize(12f);
        t2.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        row.addView(t1);
        row.addView(t2);
        row.setOnClickListener(onClick);
        return row;
    }

    private void checkCameraAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Camera permission")
                    .setMessage("TravelBudget needs Camera access to capture trip bill photos offline on your device.")
                    .setNegativeButton("Not now", null)
                    .setPositiveButton("Allow", (d, w) -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA))
                    .show();
        }
    }

    private void launchCamera() {
        File camFile = new File(getCacheDir(), "cam_" + System.currentTimeMillis() + ".jpg");
        cameraOutputUri = FileProvider.getUriForFile(
                this, getPackageName() + ".fileprovider", camFile);
        takePictureLauncher.launch(cameraOutputUri);
    }

    private void openReviewPhoto(Uri uri) {
        Intent intent = new Intent(this, ReviewPhotoActivity.class);
        intent.putExtra(ReviewPhotoActivity.EXTRA_IMAGE_URI, uri.toString());
        reviewPhotoLauncher.launch(intent);
    }

    private void updateBillButtonState() {
        boolean hasBill = pendingReceiptPath != null && !receiptRemoved;
        binding.btnBillPhoto.setText(hasBill ? "Bill attached ✓" : "Bill photo");
    }

    private void seedCustomFromEqualIfEmpty() {
        long total = Math.max(0L, MoneyUtils.parseToPaise(binding.etAmount.getText().toString()));
        List<Long> orderedIds = getOrderedSelectedIds();
        boolean hasAnyPositive = false;
        for (Long id : orderedIds) {
            Long val = customSharePaiseMap.get(id);
            if (val != null && val > 0) {
                hasAnyPositive = true;
                break;
            }
        }
        if (!hasAnyPositive && total > 0 && !orderedIds.isEmpty()) {
            List<ExpenseDao.ParticipantShare> eq = ExpenseDao.buildEqualShares(total, orderedIds);
            for (ExpenseDao.ParticipantShare ps : eq) {
                customSharePaiseMap.put(ps.memberId, ps.sharePaise);
            }
        }
    }

    private List<Long> getOrderedSelectedIds() {
        List<Long> ids = new ArrayList<>();
        for (Member m : members) {
            if (selectedParticipantIds.contains(m.getId())) {
                ids.add(m.getId());
            }
        }
        return ids;
    }

    private void renderCategoryGrid() {
        binding.gridCategories.removeAllViews();
        for (Category cat : categories) {
            binding.gridCategories.addView(buildCategoryTile(cat, false));
        }
        Category customBtn = new Category(-1L, "Custom", "tag", "#1A2742", false);
        binding.gridCategories.addView(buildCategoryTile(customBtn, true));
    }

    private View buildCategoryTile(Category cat, boolean isCustomTile) {
        boolean selected = !isCustomTile && cat.getId() == selectedCategoryId;

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        int pad = dp(8);
        tile.setPadding(pad, dp(10), pad, dp(10));

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        int m = dp(4);
        lp.setMargins(m, m, m, m);
        tile.setLayoutParams(lp);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(ContextCompat.getColor(this, selected ? R.color.accent : R.color.card_bg));
        bg.setStroke(dp(1), ContextCompat.getColor(this, selected ? R.color.accent : R.color.card_border));
        tile.setBackground(bg);

        LinearLayout iconBox = new LinearLayout(this);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setCornerRadius(dp(10));
        try {
            boxBg.setColor(Color.parseColor(cat.getColor()));
        } catch (Exception e) {
            boxBg.setColor(ContextCompat.getColor(this, R.color.surface_input));
        }
        iconBox.setBackground(boxBg);

        if (isCustomTile) {
            TextView plus = new TextView(this);
            plus.setText("+");
            plus.setTextColor(ContextCompat.getColor(this, R.color.accent));
            plus.setTextSize(18f);
            iconBox.addView(plus);
        } else {
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
            iv.setImageResource(ExpenseAdapter.getIconRes(cat.getIcon()));
            iv.setColorFilter(ContextCompat.getColor(this, R.color.white));
            iconBox.addView(iv);
        }

        TextView label = new TextView(this);
        String shortName = cat.getName().split(" ")[0];
        if (shortName.equalsIgnoreCase("Other")) shortName = "Other";
        label.setText(isCustomTile ? "Custom" : shortName);
        label.setTextSize(11f);
        label.setMaxLines(1);
        label.setPadding(0, dp(6), 0, 0);
        label.setTextColor(ContextCompat.getColor(this, selected ? R.color.text_on_accent : R.color.text_primary));

        tile.addView(iconBox);
        tile.addView(label);

        tile.setOnClickListener(v -> {
            if (isCustomTile) {
                CategoryEditorSheet.show(this, null, newId -> {
                    categories = tripDao.getAllCategories();
                    if (newId > 0) selectedCategoryId = newId;
                    renderCategoryGrid();
                });
            } else {
                selectedCategoryId = cat.getId();
                renderCategoryGrid();
            }
        });
        return tile;
    }

    private void pickDateTime() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDateTimeMs);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar picked = Calendar.getInstance();
            picked.setTimeInMillis(selectedDateTimeMs);
            picked.set(Calendar.YEAR, year);
            picked.set(Calendar.MONTH, month);
            picked.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(this, (tView, hourOfDay, minute) -> {
                picked.set(Calendar.HOUR_OF_DAY, hourOfDay);
                picked.set(Calendar.MINUTE, minute);
                selectedDateTimeMs = picked.getTimeInMillis();
                renderDateTime();
            }, picked.get(Calendar.HOUR_OF_DAY), picked.get(Calendar.MINUTE), false).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void renderDateTime() {
        binding.tvDateTime.setText(DateUtils.formatDateTime(selectedDateTimeMs));
    }

    private void renderPaymentChips() {
        styleChip(binding.chipPayCash, Expense.PAY_CASH.equalsIgnoreCase(selectedPayment));
        styleChip(binding.chipPayUpi, Expense.PAY_UPI.equalsIgnoreCase(selectedPayment));
        styleChip(binding.chipPayCard, Expense.PAY_CARD.equalsIgnoreCase(selectedPayment));
    }

    private void renderGroupSection() {
        if (!trip.isGroup()) {
            binding.cardGroupSplit.setVisibility(View.GONE);
            return;
        }
        binding.cardGroupSplit.setVisibility(View.VISIBLE);

        binding.layoutPayerChips.removeAllViews();
        for (Member m : members) {
            TextView chip = buildMemberChip(m.getName(), m.getId() == selectedPayerId);
            chip.setOnClickListener(v -> {
                selectedPayerId = m.getId();
                if (Expense.SPLIT_PERSONAL.equals(selectedSplitType)) {
                    selectedParticipantIds.clear();
                    selectedParticipantIds.add(selectedPayerId);
                }
                renderGroupSection();
            });
            binding.layoutPayerChips.addView(chip);
        }

        binding.layoutParticipantChips.removeAllViews();
        for (Member m : members) {
            boolean isJoined = selectedParticipantIds.contains(m.getId());
            TextView chip = buildMemberChip(m.getName(), isJoined);
            chip.setOnClickListener(v -> {
                if (Expense.SPLIT_PERSONAL.equals(selectedSplitType)) {
                    selectedParticipantIds.clear();
                    selectedParticipantIds.add(m.getId());
                } else {
                    if (isJoined && selectedParticipantIds.size() > 1) {
                        selectedParticipantIds.remove(m.getId());
                    } else {
                        selectedParticipantIds.add(m.getId());
                    }
                }
                renderGroupSection();
            });
            binding.layoutParticipantChips.addView(chip);
        }

        styleChip(binding.chipSplitEqual, Expense.SPLIT_EQUAL.equals(selectedSplitType));
        styleChip(binding.chipSplitCustom, Expense.SPLIT_CUSTOM.equals(selectedSplitType));
        styleChip(binding.chipSplitPersonal, Expense.SPLIT_PERSONAL.equals(selectedSplitType));

        renderSplitRows();
    }

    private void renderSplitRows() {
        if (!trip.isGroup()) return;
        binding.layoutSplitRows.removeAllViews();

        long totalPaise = Math.max(0L, MoneyUtils.parseToPaise(binding.etAmount.getText().toString()));
        List<Long> orderedIds = getOrderedSelectedIds();

        if (Expense.SPLIT_CUSTOM.equals(selectedSplitType)) {
            binding.rowRemainingAssign.setVisibility(View.VISIBLE);
            binding.tvSplitPreview.setText("Enter each participant's share until Remaining = ₹0");

            for (Member m : members) {
                if (!selectedParticipantIds.contains(m.getId())) continue;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(4), 0, dp(4));

                TextView tvName = new TextView(this);
                tvName.setText(m.getName());
                tvName.setTextSize(14f);
                tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                EditText etShare = new EditText(this);
                etShare.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                etShare.setHint("₹0");
                etShare.setHintTextColor(ContextCompat.getColor(this, R.color.text_muted));
                etShare.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                etShare.setTextSize(14f);
                etShare.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                etShare.setBackgroundResource(R.drawable.bg_input);
                etShare.setPadding(dp(12), dp(8), dp(12), dp(8));
                etShare.setLayoutParams(new LinearLayout.LayoutParams(dp(120), dp(44)));

                long existingShare = customSharePaiseMap.containsKey(m.getId()) ? customSharePaiseMap.get(m.getId()) : 0L;
                if (existingShare > 0) {
                    etShare.setText(MoneyUtils.paiseToInputString(existingShare));
                }

                final long mId = m.getId();
                etShare.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                    @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                        long val = MoneyUtils.parseToPaise(s.toString());
                        customSharePaiseMap.put(mId, Math.max(0L, val));
                        updateCustomRemaining();
                    }
                    @Override public void afterTextChanged(Editable s) {}
                });

                row.addView(tvName);
                row.addView(etShare);
                binding.layoutSplitRows.addView(row);
            }
            updateCustomRemaining();
        } else {
            binding.rowRemainingAssign.setVisibility(View.GONE);
            List<ExpenseDao.ParticipantShare> eqShares = ExpenseDao.buildEqualShares(totalPaise, orderedIds);
            Map<Long, Long> shareById = new HashMap<>();
            for (ExpenseDao.ParticipantShare ps : eqShares) {
                shareById.put(ps.memberId, ps.sharePaise);
            }

            for (Member m : members) {
                if (!selectedParticipantIds.contains(m.getId())) continue;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, dp(4), 0, dp(4));

                TextView tvName = new TextView(this);
                tvName.setText(m.getName());
                tvName.setTextSize(14f);
                tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                long shareVal = shareById.containsKey(m.getId()) ? shareById.get(m.getId()) : 0L;
                TextView tvAmt = new TextView(this);
                tvAmt.setText(MoneyUtils.format(shareVal));
                tvAmt.setTextSize(14f);
                tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
                tvAmt.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

                row.addView(tvName);
                row.addView(tvAmt);
                binding.layoutSplitRows.addView(row);
            }

            if (Expense.SPLIT_PERSONAL.equals(selectedSplitType)) {
                binding.tvSplitPreview.setText("Personal expense (1 participant)");
            } else {
                binding.tvSplitPreview.setText("Equal split among " + orderedIds.size() + " selected participants");
            }
        }
    }

    private long getRemainingCustomPaise() {
        long totalPaise = Math.max(0L, MoneyUtils.parseToPaise(binding.etAmount.getText().toString()));
        long assigned = 0L;
        for (Long mId : selectedParticipantIds) {
            Long val = customSharePaiseMap.get(mId);
            if (val != null) assigned += val;
        }
        return totalPaise - assigned;
    }

    private void updateCustomRemaining() {
        long rem = getRemainingCustomPaise();
        if (rem == 0) {
            binding.tvRemainingValue.setText("₹0");
            binding.tvRemainingValue.setTextColor(ContextCompat.getColor(this, R.color.success));
        } else if (rem > 0) {
            binding.tvRemainingValue.setText(MoneyUtils.format(rem) + " left");
            binding.tvRemainingValue.setTextColor(ContextCompat.getColor(this, R.color.warning_light));
        } else {
            binding.tvRemainingValue.setText("Over by " + MoneyUtils.format(Math.abs(rem)));
            binding.tvRemainingValue.setTextColor(ContextCompat.getColor(this, R.color.danger));
        }
    }

    private TextView buildMemberChip(String name, boolean selected) {
        TextView chip = new TextView(this);
        chip.setText(name);
        chip.setTextSize(13f);
        chip.setGravity(Gravity.CENTER);
        chip.setBackgroundResource(R.drawable.bg_chip_selector);
        chip.setSelected(selected);
        chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.text_on_accent : R.color.text_primary));
        chip.setPadding(dp(16), 0, dp(16), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        lp.setMarginEnd(dp(8));
        chip.setLayoutParams(lp);
        return chip;
    }

    private void attemptSave() {
        long paise = MoneyUtils.parseToPaise(binding.etAmount.getText().toString());
        if (paise <= 0) {
            binding.tvAmountError.setText("Enter an amount greater than ₹0");
            binding.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }
        if (paise > 999_999_999L) {
            binding.tvAmountError.setText("Maximum 7 digits allowed");
            binding.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }

        if (trip.isGroup() && Expense.SPLIT_CUSTOM.equals(selectedSplitType)) {
            long rem = getRemainingCustomPaise();
            if (rem != 0) {
                Toast.makeText(this,
                        "Custom shares must equal total amount (Remaining: " + MoneyUtils.format(rem) + ")",
                        Toast.LENGTH_LONG).show();
                return;
            }
        }

        long tripStart = DateUtils.startOfDay(trip.getStartDate());
        long tripEnd = DateUtils.endOfDay(trip.getEndDate());
        if (selectedDateTimeMs < tripStart || selectedDateTimeMs > tripEnd) {
            new AlertDialog.Builder(this)
                    .setTitle("Date outside trip dates")
                    .setMessage("This expense date (" + DateUtils.formatDate(selectedDateTimeMs)
                            + ") is outside the trip dates. Save anyway?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Save anyway", (d, w) -> saveToDb(paise))
                    .show();
        } else {
            saveToDb(paise);
        }
    }

    private void saveToDb(long paise) {
        Expense exp = existingExpense != null ? existingExpense : new Expense();
        exp.setTripId(tripId);
        exp.setCategoryId(selectedCategoryId);
        exp.setAmountPaise(paise);
        exp.setDateTime(selectedDateTimeMs);
        exp.setPlace(binding.etPlace.getText().toString().trim());
        exp.setNotes(binding.etNotes.getText().toString().trim());
        exp.setPaymentMethod(selectedPayment);

        List<ExpenseDao.ParticipantShare> shares = new ArrayList<>();
        if (trip.isGroup()) {
            exp.setPayerMemberId(selectedPayerId);
            exp.setSplitType(selectedSplitType);
            List<Long> orderedIds = getOrderedSelectedIds();

            if (Expense.SPLIT_CUSTOM.equals(selectedSplitType)) {
                for (Long mId : orderedIds) {
                    long s = customSharePaiseMap.containsKey(mId) ? customSharePaiseMap.get(mId) : 0L;
                    if (s > 0) {
                        shares.add(new ExpenseDao.ParticipantShare(mId, "", s));
                    }
                }
            } else {
                shares = ExpenseDao.buildEqualShares(paise, orderedIds);
            }
        } else {
            exp.setPayerMemberId(0L);
            exp.setSplitType(Expense.SPLIT_PERSONAL);
        }

        long savedExpId;
        if (existingExpense != null) {
            expenseDao.updateExpense(exp, shares);
            savedExpId = existingExpense.getId();
            Toast.makeText(this, "Expense updated", Toast.LENGTH_SHORT).show();
        } else {
            exp.setReviewStatus(Expense.REVIEW_PENDING);
            savedExpId = expenseDao.insertExpense(exp, shares);
            Toast.makeText(this, "Expense saved", Toast.LENGTH_SHORT).show();
        }

        if (savedExpId > 0) {
            if (receiptRemoved) {
                receiptDao.removeReceipt(savedExpId);
            } else if (pendingReceiptPath != null) {
                String finalPath = ImageUtils.saveFinalTripReceipt(this, pendingReceiptPath, tripId, savedExpId);
                if (finalPath != null) {
                    receiptDao.attachReceipt(savedExpId, finalPath);
                }
            }
        }

        setResult(RESULT_OK);
        finish();
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}