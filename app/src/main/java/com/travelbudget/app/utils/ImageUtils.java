package com.travelbudget.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * TravelBudget - Receipt Image Decoding, EXIF Rotation, <=1280px Compression & Private Storage
 * Saves bills under app-private files/receipts/<tripId>/<expenseId>.jpg
 *
 * @author Yash Parmar
 */
public final class ImageUtils {

    public static final int MAX_DIM = 1280;

    private ImageUtils() {
    }

    public static Bitmap decodeSampledRotatedBitmap(Context ctx, Uri uri, int maxDim) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(is, null, opts);
            }

            int sampleSize = 1;
            int w = opts.outWidth;
            int h = opts.outHeight;
            while (w / sampleSize > maxDim * 2 || h / sampleSize > maxDim * 2) {
                sampleSize *= 2;
            }

            BitmapFactory.Options loadOpts = new BitmapFactory.Options();
            loadOpts.inSampleSize = sampleSize;
            Bitmap decoded;
            try (InputStream is2 = ctx.getContentResolver().openInputStream(uri)) {
                decoded = BitmapFactory.decodeStream(is2, null, loadOpts);
            }
            if (decoded == null) return null;

            int rotation = getExifRotation(ctx, uri);
            if (rotation != 0) {
                Matrix matrix = new Matrix();
                matrix.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(
                        decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
                if (rotated != decoded) decoded.recycle();
                decoded = rotated;
            }

            return scaleDown(decoded, maxDim);
        } catch (Exception e) {
            return null;
        }
    }

    public static Bitmap scaleDown(Bitmap src, int maxDim) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxDim && h <= maxDim) return src;

        float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
        int newW = Math.max(1, Math.round(w * ratio));
        int newH = Math.max(1, Math.round(h * ratio));
        Bitmap scaled = Bitmap.createScaledBitmap(src, newW, newH, true);
        if (scaled != src) src.recycle();
        return scaled;
    }

    public static String saveTempCropped(Context ctx, Bitmap bitmap) {
        try {
            Bitmap finalBmp = scaleDown(bitmap, MAX_DIM);
            File tempFile = new File(ctx.getCacheDir(), "crop_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            return tempFile.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static String saveFinalTripReceipt(Context ctx, String sourcePath, long tripId, long expenseId) {
        if (sourcePath == null) return null;
        File src = new File(sourcePath);
        if (!src.exists()) return null;

        File dir = new File(ctx.getFilesDir(), "receipts/" + tripId);
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File dest = new File(dir, expenseId + ".jpg");
        if (src.getAbsolutePath().equals(dest.getAbsolutePath())) {
            return dest.getAbsolutePath();
        }

        try {
            Bitmap bmp = BitmapFactory.decodeFile(src.getAbsolutePath());
            if (bmp == null) return null;
            Bitmap scaled = scaleDown(bmp, MAX_DIM);
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            if (!scaled.isRecycled()) scaled.recycle();
            if (src.getAbsolutePath().contains(ctx.getCacheDir().getAbsolutePath())) {
                deleteFileQuietly(src.getAbsolutePath());
            }
            return dest.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static void deleteFileQuietly(String path) {
        if (path == null) return;
        try {
            File f = new File(path);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        } catch (Exception ignored) {
        }
    }

    private static int getExifRotation(Context ctx, Uri uri) {
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) return 0;
            ExifInterface exif = new ExifInterface(is);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) return 90;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_180) return 180;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_270) return 270;
        } catch (Exception ignored) {
        }
        return 0;
    }
}