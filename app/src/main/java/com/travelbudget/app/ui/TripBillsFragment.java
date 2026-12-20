package com.travelbudget.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ReceiptGridAdapter;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.ReceiptDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.databinding.FragmentTripBillsBinding;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.ReceiptItem;
import com.travelbudget.app.model.Trip;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.ImageUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TravelBudget - Bills & Receipts 2-Column Gallery Tab
 * @author Yash Parmar
 */
public class TripBillsFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_HOTEL = 2;
    private static final int FILTER_FOOD = 3;
    private static final int FILTER_PETROL = 4;

    private FragmentTripBillsBinding binding;
    private ReceiptDao receiptDao;
    private ExpenseDao expenseDao;
    private TripDao tripDao;
    private ReceiptGridAdapter adapter;

    private long tripId;
    private Trip trip;
    private final List<ReceiptItem> allReceipts = new ArrayList<>();
    private int currentFilter = FILTER_ALL;
    private String searchQuery = "";

    private long targetExpenseIdForAttach = -1L;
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
                if (res.getResultCode() == android.app.Activity.RESULT_OK
                        && res.getData() != null && targetExpenseIdForAttach > 0) {
                    String tempPath = res.getData().getStringExtra(ReviewPhotoActivity.EXTRA_RESULT_PATH);
                    String finalPath = ImageUtils.saveFinalTripReceipt(
                            requireContext(), tempPath, tripId, targetExpenseIdForAttach);
                    if (finalPath != null) {
                        receiptDao.attachReceipt(targetExpenseIdForAttach, finalPath);
                        Toast.makeText(requireContext(), "Bill attached!", Toast.LENGTH_SHORT).show();
                        loadBills();
                    }
                } else if (res.getResultCode() == ReviewPhotoActivity.RESULT_RETAKE) {
                    if ("camera".equals(lastSource)) checkCameraAndLaunch();
                    else pickGalleryLauncher.launch("image/*");
                }
            });

    public static TripBillsFragment newInstance(long tripId) {
        TripBillsFragment f = new TripBillsFragment();
        Bundle b = new Bundle();
        b.putLong(ARG_TRIP_ID, tripId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripBillsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        receiptDao = new ReceiptDao(requireContext());
        expenseDao = new ExpenseDao(requireContext());
        tripDao = new TripDao(requireContext());
        tripId = getArguments() != null ? getArguments().getLong(ARG_TRIP_ID, -1L) : -1L;

        adapter = new ReceiptGridAdapter(item -> {
            Intent intent = new Intent(requireContext(), ReceiptViewerActivity.class);
            intent.putExtra(ReceiptViewerActivity.EXTRA_EXPENSE_ID, item.getExpenseId());
            startActivity(intent);
        });

        binding.rvBillsGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvBillsGrid.setAdapter(adapter);

        binding.chipBillAll.setOnClickListener(v -> { currentFilter = FILTER_ALL; applyFilters(); });
        binding.chipBillToday.setOnClickListener(v -> { currentFilter = FILTER_TODAY; applyFilters(); });
        binding.chipBillHotel.setOnClickListener(v -> { currentFilter = FILTER_HOTEL; applyFilters(); });
        binding.chipBillFood.setOnClickListener(v -> { currentFilter = FILTER_FOOD; applyFilters(); });
        binding.chipBillPetrol.setOnClickListener(v -> { currentFilter = FILTER_PETROL; applyFilters(); });

        binding.etSearchBills.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ENGLISH) : "";
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnBillsCamera.setOnClickListener(v -> pickExpenseThenCapture(true));
        binding.btnBillsGallery.setOnClickListener(v -> pickExpenseThenCapture(false));
        binding.btnEmptyAddBill.setOnClickListener(v -> pickExpenseThenCapture(false));

        loadBills();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadBills();
    }

    private void pickExpenseThenCapture(boolean useCamera) {
        if (trip != null && trip.isCompleted()) {
            Toast.makeText(requireContext(), "Completed trip is locked.", Toast.LENGTH_SHORT).show();
            return;
        }
        List<Expense> expenses = expenseDao.getExpensesForTrip(tripId);
        if (expenses.isEmpty()) {
            Toast.makeText(requireContext(), "Add an expense first, then attach its bill.", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(requireContext(), AddEditExpenseActivity.class);
            intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId);
            startActivity(intent);
            return;
        }

        String[] labels = new String[expenses.size()];
        for (int i = 0; i < expenses.size(); i++) {
            Expense e = expenses.get(i);
            String hasTag = (e.getReceiptPath() != null && !e.getReceiptPath().isEmpty()) ? " (Has bill)" : "";
            labels[i] = e.getCategoryName() + " · " + MoneyUtils.format(e.getAmountPaise())
                    + " · " + DateUtils.formatShortDate(e.getDateTime()) + hasTag;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Attach bill to expense")
                .setItems(labels, (d, which) -> {
                    targetExpenseIdForAttach = expenses.get(which).getId();
                    if (useCamera) {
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
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            camPermLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        File f = new File(requireContext().getCacheDir(), "cam_" + System.currentTimeMillis() + ".jpg");
        cameraOutputUri = FileProvider.getUriForFile(
                requireContext(), requireContext().getPackageName() + ".fileprovider", f);
        takePicLauncher.launch(cameraOutputUri);
    }

    private void openCrop(Uri uri) {
        Intent intent = new Intent(requireContext(), ReviewPhotoActivity.class);
        intent.putExtra(ReviewPhotoActivity.EXTRA_IMAGE_URI, uri.toString());
        cropLauncher.launch(intent);
    }

    public void loadBills() {
        if (binding == null || receiptDao == null || tripId <= 0) return;
        trip = tripDao.getTripById(tripId);
        binding.rowBillsBottomBar.setVisibility(trip != null && trip.isCompleted() ? View.GONE : View.VISIBLE);

        allReceipts.clear();
        allReceipts.addAll(receiptDao.getReceiptsForTrip(tripId));
        applyFilters();
    }

    private void applyFilters() {
        styleChip(binding.chipBillAll, currentFilter == FILTER_ALL);
        styleChip(binding.chipBillToday, currentFilter == FILTER_TODAY);
        styleChip(binding.chipBillHotel, currentFilter == FILTER_HOTEL);
        styleChip(binding.chipBillFood, currentFilter == FILTER_FOOD);
        styleChip(binding.chipBillPetrol, currentFilter == FILTER_PETROL);

        long todayStart = DateUtils.startOfDay(System.currentTimeMillis());
        long todayEnd = DateUtils.endOfDay(System.currentTimeMillis());

        List<ReceiptItem> filtered = new ArrayList<>();
        for (ReceiptItem r : allReceipts) {
            String cat = r.getCategoryName() != null ? r.getCategoryName().toLowerCase(Locale.ENGLISH) : "";
            if (currentFilter == FILTER_TODAY && (r.getDateTime() < todayStart || r.getDateTime() > todayEnd)) continue;
            if (currentFilter == FILTER_HOTEL && !cat.contains("hotel")) continue;
            if (currentFilter == FILTER_FOOD && !(cat.contains("tea") || cat.contains("breakfast")
                    || cat.contains("lunch") || cat.contains("dinner"))) continue;
            if (currentFilter == FILTER_PETROL && !cat.contains("petrol")) continue;

            if (!searchQuery.isEmpty()) {
                String dateStr = DateUtils.formatDate(r.getDateTime()).toLowerCase(Locale.ENGLISH);
                String amt = MoneyUtils.paiseToInputString(r.getAmountPaise());
                String place = r.getPlace() != null ? r.getPlace().toLowerCase(Locale.ENGLISH) : "";
                String notes = r.getNotes() != null ? r.getNotes().toLowerCase(Locale.ENGLISH) : "";
                if (!cat.contains(searchQuery) && !dateStr.contains(searchQuery)
                        && !amt.contains(searchQuery) && !place.contains(searchQuery) && !notes.contains(searchQuery)) {
                    continue;
                }
            }
            filtered.add(r);
        }

        if (filtered.isEmpty()) {
            binding.cardEmptyBills.setVisibility(View.VISIBLE);
            binding.rvBillsGrid.setVisibility(View.GONE);
        } else {
            binding.cardEmptyBills.setVisibility(View.GONE);
            binding.rvBillsGrid.setVisibility(View.VISIBLE);
            adapter.submitList(filtered);
        }
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setSelected(selected);
        int colorRes = selected ? R.color.text_on_accent : R.color.text_primary;
        chip.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}