package com.travelbudget.app.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.travelbudget.app.R;
import com.travelbudget.app.adapters.ExpenseAdapter;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - Unified Custom Category Add/Edit & Safe Delete Modal
 * @author Yash Parmar
 */
public final class CategoryEditorSheet {

    public interface OnCategorySavedListener {
        void onSaved(long categoryId);
    }

    private static final String[] ICON_KEYS = {
            "fuel", "coffee", "hotel", "bag", "ticket", "car", "toll", "tag"
    };
    private static final String[] COLORS = {
            "#1E3A8A", "#2563EB", "#0D9488", "#EA580C", "#7C3AED", "#DC2626"
    };

    private CategoryEditorSheet() {
    }

    public static void show(Context ctx, Category existing, OnCategorySavedListener listener) {
        boolean isEdit = existing != null;
        TripDao tripDao = new TripDao(ctx);

        final String[] pickedIcon = {isEdit ? existing.getIcon() : "tag"};
        final String[] pickedColor = {isEdit ? existing.getColor() : COLORS[2]};

        BottomSheetDialog sheet = new BottomSheetDialog(ctx);
        int pad = dp(ctx, 18);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(ctx, 24));

        TextView heading = new TextView(ctx);
        heading.setText(isEdit ? "Edit category" : "New category");
        heading.setTextSize(20f);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(heading);

        // Name Input
        EditText etName = new EditText(ctx);
        etName.setHint("Category name (e.g. Camping gear)");
        etName.setHintTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        etName.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        etName.setBackgroundResource(R.drawable.bg_input);
        etName.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        if (isEdit) etName.setText(existing.getName());
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 50));
        nameLp.topMargin = dp(ctx, 12);
        etName.setLayoutParams(nameLp);
        root.addView(etName);

        // Icon Grid (4x2)
        root.addView(makeLabel(ctx, "ICON"));
        GridLayout iconGrid = new GridLayout(ctx);
        iconGrid.setColumnCount(4);
        root.addView(iconGrid);

        // Color Row
        root.addView(makeLabel(ctx, "COLOUR"));
        LinearLayout colorRow = new LinearLayout(ctx);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(colorRow);

        // Live Preview Card
        root.addView(makeLabel(ctx, "PREVIEW"));
        LinearLayout previewBox = new LinearLayout(ctx);
        previewBox.setOrientation(LinearLayout.HORIZONTAL);
        previewBox.setGravity(Gravity.CENTER_VERTICAL);
        previewBox.setBackgroundResource(R.drawable.bg_card);
        previewBox.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));

        LinearLayout previewIconBox = new LinearLayout(ctx);
        previewIconBox.setGravity(Gravity.CENTER);
        previewIconBox.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38)));
        ImageView previewIv = new ImageView(ctx);
        previewIv.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 20), dp(ctx, 20)));
        previewIv.setColorFilter(ContextCompat.getColor(ctx, R.color.white));
        previewIconBox.addView(previewIv);

        TextView previewName = new TextView(ctx);
        previewName.setTextSize(15f);
        previewName.setTypeface(null, android.graphics.Typeface.BOLD);
        previewName.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        previewName.setPadding(dp(ctx, 12), 0, 0, 0);

        previewBox.addView(previewIconBox);
        previewBox.addView(previewName);
        root.addView(previewBox);

        Runnable updatePreview = () -> {
            String nm = etName.getText().toString().trim();
            previewName.setText(nm.isEmpty() ? "Category name" : nm);
            previewIv.setImageResource(ExpenseAdapter.getIconRes(pickedIcon[0]));
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(ctx, 10));
            gd.setColor(Color.parseColor(pickedColor[0]));
            previewIconBox.setBackground(gd);
        };

        Runnable[] rebuildPickers = new Runnable[1];
        rebuildPickers[0] = () -> {
            iconGrid.removeAllViews();
            for (String key : ICON_KEYS) {
                boolean sel = key.equals(pickedIcon[0]);
                LinearLayout tile = new LinearLayout(ctx);
                tile.setGravity(Gravity.CENTER);
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = dp(ctx, 48);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
                tile.setLayoutParams(lp);

                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(ctx, 12));
                bg.setColor(ContextCompat.getColor(ctx, sel ? R.color.accent : R.color.surface_input));
                tile.setBackground(bg);

                ImageView iv = new ImageView(ctx);
                iv.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 20), dp(ctx, 20)));
                iv.setImageResource(ExpenseAdapter.getIconRes(key));
                iv.setColorFilter(ContextCompat.getColor(ctx, sel ? R.color.bg_dark : R.color.text_primary));
                tile.addView(iv);
                tile.setOnClickListener(v -> {
                    pickedIcon[0] = key;
                    rebuildPickers[0].run();
                });
                iconGrid.addView(tile);
            }

            colorRow.removeAllViews();
            for (String hex : COLORS) {
                View dot = new View(ctx);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 34), dp(ctx, 34));
                lp.setMarginEnd(dp(ctx, 10));
                dot.setLayoutParams(lp);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(Color.parseColor(hex));
                if (hex.equalsIgnoreCase(pickedColor[0])) {
                    gd.setStroke(dp(ctx, 3), ContextCompat.getColor(ctx, R.color.accent));
                }
                dot.setBackground(gd);
                dot.setOnClickListener(v -> {
                    pickedColor[0] = hex;
                    rebuildPickers[0].run();
                });
                colorRow.addView(dot);
            }
            updatePreview.run();
        };
        rebuildPickers[0].run();

        etName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { updatePreview.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Action Buttons Row
        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(ctx, 16);
        btnRow.setLayoutParams(rowLp);

        if (isEdit) {
            MaterialButton btnDel = new MaterialButton(ctx, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnDel.setText("Delete");
            btnDel.setTextColor(ContextCompat.getColor(ctx, R.color.danger));
            btnDel.setCornerRadius(dp(ctx, 14));
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f);
            dLp.setMarginEnd(dp(ctx, 8));
            btnDel.setLayoutParams(dLp);
            btnDel.setOnClickListener(v -> showDeleteMoveDialog(ctx, tripDao, existing, () -> {
                sheet.dismiss();
                if (listener != null) listener.onSaved(-1L);
            }));
            btnRow.addView(btnDel);
        } else {
            MaterialButton btnCancel = new MaterialButton(ctx, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnCancel.setText("Cancel");
            btnCancel.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            btnCancel.setCornerRadius(dp(ctx, 14));
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f);
            cLp.setMarginEnd(dp(ctx, 8));
            btnCancel.setLayoutParams(cLp);
            btnCancel.setOnClickListener(v -> sheet.dismiss());
            btnRow.addView(btnCancel);
        }

        MaterialButton btnSave = new MaterialButton(ctx);
        btnSave.setText("Save category");
        btnSave.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnSave.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.primary));
        btnSave.setCornerRadius(dp(ctx, 14));
        btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f));
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("Category name required");
                return;
            }
            long excludeId = isEdit ? existing.getId() : -1L;
            if (tripDao.categoryNameExists(name, excludeId)) {
                etName.setError("Category already exists");
                return;
            }
            if (isEdit) {
                existing.setName(name);
                existing.setIcon(pickedIcon[0]);
                existing.setColor(pickedColor[0]);
                tripDao.updateCategory(existing);
                Toast.makeText(ctx, "Category updated", Toast.LENGTH_SHORT).show();
                sheet.dismiss();
                if (listener != null) listener.onSaved(existing.getId());
            } else {
                Category c = new Category(0L, name, pickedIcon[0], pickedColor[0], false);
                long newId = tripDao.insertCategory(c);
                Toast.makeText(ctx, "Category added", Toast.LENGTH_SHORT).show();
                sheet.dismiss();
                if (listener != null) listener.onSaved(newId);
            }
        });
        btnRow.addView(btnSave);

        root.addView(btnRow);
        sheet.setContentView(root);
        sheet.show();
    }

    private static void showDeleteMoveDialog(Context ctx, TripDao tripDao, Category catToDelete, Runnable onDeleted) {
        List<Category> all = tripDao.getAllCategories();
        List<Category> targets = new ArrayList<>();
        long defaultTargetId = -1L;
        for (Category c : all) {
            if (c.getId() != catToDelete.getId()) {
                targets.add(c);
                if ("Other Expenses".equalsIgnoreCase(c.getName())) {
                    defaultTargetId = c.getId();
                }
            }
        }
        if (defaultTargetId <= 0 && !targets.isEmpty()) {
            defaultTargetId = targets.get(0).getId();
        }
        final long[] chosenTargetId = {defaultTargetId};

        if (catToDelete.getExpenseCount() == 0) {
            new AlertDialog.Builder(ctx)
                    .setTitle("Delete \"" + catToDelete.getName() + "\"?")
                    .setMessage("No expenses use this category.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> {
                        tripDao.deleteCategoryAndMoveExpenses(catToDelete.getId(), chosenTargetId[0]);
                        Toast.makeText(ctx, "Category deleted", Toast.LENGTH_SHORT).show();
                        onDeleted.run();
                    })
                    .show();
            return;
        }

        BottomSheetDialog moveSheet = new BottomSheetDialog(ctx);
        int pad = dp(ctx, 18);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.card_bg));
        root.setPadding(pad, pad, pad, dp(ctx, 24));

        TextView title = new TextView(ctx);
        title.setText("Delete \"" + catToDelete.getName() + "\"?");
        title.setTextSize(19f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        root.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText(catToDelete.getExpenseCount() + " expenses use this category. Move them to:");
        sub.setTextSize(13f);
        sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        sub.setPadding(0, dp(ctx, 6), 0, dp(ctx, 12));
        root.addView(sub);

        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(ctx);
        scroll.addView(chipRow);
        root.addView(scroll);

        Runnable[] renderTargets = new Runnable[1];
        renderTargets[0] = () -> {
            chipRow.removeAllViews();
            for (Category t : targets) {
                boolean sel = t.getId() == chosenTargetId[0];
                TextView chip = new TextView(ctx);
                chip.setText(t.getName());
                chip.setTextSize(13f);
                chip.setGravity(Gravity.CENTER);
                chip.setBackgroundResource(R.drawable.bg_chip_selector);
                chip.setSelected(sel);
                chip.setTextColor(ContextCompat.getColor(ctx, sel ? R.color.text_on_accent : R.color.text_primary));
                chip.setPadding(dp(ctx, 16), 0, dp(ctx, 16), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(ctx, 44));
                lp.setMarginEnd(dp(ctx, 8));
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> {
                    chosenTargetId[0] = t.getId();
                    renderTargets[0].run();
                });
                chipRow.addView(chip);
            }
        };
        renderTargets[0].run();

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(ctx, 18);
        btnRow.setLayoutParams(rLp);

        MaterialButton btnCancel = new MaterialButton(ctx, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        btnCancel.setCornerRadius(dp(ctx, 14));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f);
        cLp.setMarginEnd(dp(ctx, 8));
        btnCancel.setLayoutParams(cLp);
        btnCancel.setOnClickListener(v -> moveSheet.dismiss());
        btnRow.addView(btnCancel);

        MaterialButton btnMove = new MaterialButton(ctx);
        btnMove.setText("Delete & move");
        btnMove.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnMove.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.danger_dark));
        btnMove.setCornerRadius(dp(ctx, 14));
        btnMove.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f));
        btnMove.setOnClickListener(v -> {
            tripDao.deleteCategoryAndMoveExpenses(catToDelete.getId(), chosenTargetId[0]);
            Toast.makeText(ctx, "Category deleted & expenses moved", Toast.LENGTH_SHORT).show();
            moveSheet.dismiss();
            onDeleted.run();
        });
        btnRow.addView(btnMove);

        root.addView(btnRow);
        moveSheet.setContentView(root);
        moveSheet.show();
    }

    private static TextView makeLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        tv.setPadding(0, dp(ctx, 14), 0, dp(ctx, 6));
        return tv;
    }

    private static int dp(Context ctx, int val) {
        return Math.round(val * ctx.getResources().getDisplayMetrics().density);
    }
}