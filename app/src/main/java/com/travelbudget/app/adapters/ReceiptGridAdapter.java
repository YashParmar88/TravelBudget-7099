package com.travelbudget.app.adapters;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.travelbudget.app.R;
import com.travelbudget.app.databinding.ItemReceiptGridBinding;
import com.travelbudget.app.model.ReceiptItem;
import com.travelbudget.app.utils.DateUtils;
import com.travelbudget.app.utils.MoneyUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - 2-Column Receipt Gallery Adapter
 * @author Yash Parmar
 */
public class ReceiptGridAdapter extends RecyclerView.Adapter<ReceiptGridAdapter.ViewHolder> {

    public interface OnReceiptClickListener {
        void onReceiptClick(ReceiptItem item);
    }

    private final List<ReceiptItem> items = new ArrayList<>();
    private final OnReceiptClickListener listener;

    public ReceiptGridAdapter(OnReceiptClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<ReceiptItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemReceiptGridBinding b = ItemReceiptGridBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(b);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        ReceiptItem item = items.get(pos);
        h.b.tvReceiptAmount.setText(MoneyUtils.format(item.getAmountPaise()));

        String shortCat = item.getCategoryName() != null ? item.getCategoryName().split(" ")[0] : "Bill";
        h.b.tvReceiptMeta.setText(shortCat + " · " + DateUtils.formatShortDate(item.getDateTime()));

        Bitmap thumb = decodeThumb(item.getFilePath(), 420);
        if (thumb != null) {
            h.b.ivReceiptThumb.setImageBitmap(thumb);
        } else {
            h.b.ivReceiptThumb.setImageResource(R.drawable.ic_doc);
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onReceiptClick(item);
        });
    }

    private Bitmap decodeThumb(String path, int reqSize) {
        if (path == null) return null;
        File f = new File(path);
        if (!f.exists()) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            int sample = 1;
            while (opts.outWidth / sample > reqSize || opts.outHeight / sample > reqSize) {
                sample *= 2;
            }
            BitmapFactory.Options load = new BitmapFactory.Options();
            load.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, load);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemReceiptGridBinding b;
        ViewHolder(ItemReceiptGridBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}