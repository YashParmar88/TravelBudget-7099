package com.travelbudget.app.utils;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import androidx.core.content.FileProvider;

import com.travelbudget.app.data.db.DatabaseHelper;
import com.travelbudget.app.data.db.DbContract.Categories;
import com.travelbudget.app.data.db.DbContract.ExpenseParticipants;
import com.travelbudget.app.data.db.DbContract.Expenses;
import com.travelbudget.app.data.db.DbContract.Members;
import com.travelbudget.app.data.db.DbContract.Receipts;
import com.travelbudget.app.data.db.DbContract.Settlements;
import com.travelbudget.app.data.db.DbContract.Trips;
import com.travelbudget.app.data.db.TripDao;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * TravelBudget - Single-File Local JSON Backup & Validated Restore
 * @author Yash Parmar
 */
public final class BackupManager {

    public static class BackupResult {
        public String filePath;
        public String fileName;
        public long sizeBytes;
        public long createdAt;
    }

    public static class ParsedBackup {
        public JSONObject root;
        public long createdAt;
        public int tripCount;
        public int expenseCount;
    }

    private BackupManager() {
    }

    public static BackupResult createBackup(Context ctx, boolean includePhotos) {
        try {
            SQLiteDatabase db = DatabaseHelper.getInstance(ctx).getReadableDatabase();
            JSONObject root = new JSONObject();
            long now = System.currentTimeMillis();

            root.put("app", "TravelBudget");
            root.put("schema_version", 1);
            root.put("created_at", now);
            root.put("developer", "Yash Parmar");

            root.put("trips", dumpTable(db, Trips.TABLE));
            root.put("members", dumpTable(db, Members.TABLE));
            root.put("categories", dumpTable(db, Categories.TABLE));
            root.put("expenses", dumpTable(db, Expenses.TABLE));
            root.put("expense_participants", dumpTable(db, ExpenseParticipants.TABLE));
            root.put("settlements", dumpTable(db, Settlements.TABLE));

            JSONArray recArr = dumpTable(db, Receipts.TABLE);
            if (includePhotos) {
                for (int i = 0; i < recArr.length(); i++) {
                    JSONObject obj = recArr.getJSONObject(i);
                    String path = obj.optString(Receipts.COL_FILE_PATH, "");
                    if (!path.isEmpty() && new File(path).exists()) {
                        byte[] bytes = readFileBytes(new File(path));
                        if (bytes != null) {
                            obj.put("image_base64", Base64.encodeToString(bytes, Base64.NO_WRAP));
                        }
                    }
                }
            }
            root.put("receipts", recArr);

            File dir = new File(ctx.getFilesDir(), "backups");
            if (!dir.exists()) dir.mkdirs();
            String fileName = "TravelBudget_Backup_" + now + ".json";
            File out = new File(dir, fileName);

            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(root.toString().getBytes(StandardCharsets.UTF_8));
            }
            copyToDocuments(ctx, out, fileName);

            TripDao tripDao = new TripDao(ctx);
            tripDao.setSetting("last_backup_path", out.getAbsolutePath());
            tripDao.setSetting("last_backup_time", String.valueOf(now));
            tripDao.setSetting("last_backup_size", String.valueOf(out.length()));
            tripDao.setSetting("last_backup_label", DateUtils.formatShortDate(now));

            BackupResult res = new BackupResult();
            res.filePath = out.getAbsolutePath();
            res.fileName = fileName;
            res.sizeBytes = out.length();
            res.createdAt = now;
            return res;
        } catch (Exception e) {
            return null;
        }
    }

    private static void copyToDocuments(Context ctx, File srcFile, String fileName) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/TravelBudget");
                Uri uri = ctx.getContentResolver().insert(MediaStore.Files.getContentUri("external"), cv);
                if (uri == null) return;
                try (InputStream in = new FileInputStream(srcFile);
                     OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
                    if (out == null) return;
                    byte[] buf = new byte[4096];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static ParsedBackup validateBackupUri(Context ctx, Uri uri) {
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);

            JSONObject root = new JSONObject(sb.toString());
            if (!"TravelBudget".equals(root.optString("app"))) return null;
            if (!root.has("trips") || !root.has("categories")) return null;

            ParsedBackup parsed = new ParsedBackup();
            parsed.root = root;
            parsed.createdAt = root.optLong("created_at", System.currentTimeMillis());
            parsed.tripCount = root.getJSONArray("trips").length();
            parsed.expenseCount = root.has("expenses") ? root.getJSONArray("expenses").length() : 0;
            return parsed;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean restoreBackup(Context ctx, ParsedBackup parsed) {
        if (parsed == null || parsed.root == null) return false;
        SQLiteDatabase db = DatabaseHelper.getInstance(ctx).getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(Receipts.TABLE, null, null);
            db.delete(Settlements.TABLE, null, null);
            db.delete(ExpenseParticipants.TABLE, null, null);
            db.delete(Expenses.TABLE, null, null);
            db.delete(Members.TABLE, null, null);
            db.delete(Trips.TABLE, null, null);
            db.delete(Categories.TABLE, null, null);

            restoreArray(db, Categories.TABLE, parsed.root.optJSONArray("categories"));
            restoreArray(db, Trips.TABLE, parsed.root.optJSONArray("trips"));
            restoreArray(db, Members.TABLE, parsed.root.optJSONArray("members"));
            restoreArray(db, Expenses.TABLE, parsed.root.optJSONArray("expenses"));
            restoreArray(db, ExpenseParticipants.TABLE, parsed.root.optJSONArray("expense_participants"));
            restoreArray(db, Settlements.TABLE, parsed.root.optJSONArray("settlements"));

            JSONArray receipts = parsed.root.optJSONArray("receipts");
            if (receipts != null) {
                File recDir = new File(ctx.getFilesDir(), "receipts/restored");
                if (!recDir.exists()) recDir.mkdirs();

                for (int i = 0; i < receipts.length(); i++) {
                    JSONObject obj = receipts.getJSONObject(i);
                    String b64 = obj.optString("image_base64", "");
                    String filePath = obj.optString(Receipts.COL_FILE_PATH, "");
                    if (!b64.isEmpty()) {
                        long expId = obj.optLong(Receipts.COL_EXPENSE_ID, i);
                        File dest = new File(recDir, expId + "_" + System.currentTimeMillis() + ".jpg");
                        byte[] data = Base64.decode(b64, Base64.DEFAULT);
                        try (FileOutputStream fos = new FileOutputStream(dest)) {
                            fos.write(data);
                        }
                        filePath = dest.getAbsolutePath();
                    }
                    ContentValues cv = new ContentValues();
                    cv.put(Receipts.COL_ID, obj.optLong(Receipts.COL_ID));
                    cv.put(Receipts.COL_EXPENSE_ID, obj.optLong(Receipts.COL_EXPENSE_ID));
                    cv.put(Receipts.COL_FILE_PATH, filePath);
                    cv.put(Receipts.COL_CREATED_AT, obj.optLong(Receipts.COL_CREATED_AT));
                    db.insert(Receipts.TABLE, null, cv);
                }
            }

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public static void shareBackupFile(Context ctx, String path) {
        try {
            File f = new File(path);
            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(i, "Save or Share Backup File"));
        } catch (Exception ignored) {
        }
    }

    private static JSONArray dumpTable(SQLiteDatabase db, String table) throws Exception {
        JSONArray arr = new JSONArray();
        try (Cursor c = db.rawQuery("SELECT * FROM " + table, null)) {
            String[] cols = c.getColumnNames();
            while (c.moveToNext()) {
                JSONObject obj = new JSONObject();
                for (int i = 0; i < cols.length; i++) {
                    int type = c.getType(i);
                    if (type == Cursor.FIELD_TYPE_NULL) obj.put(cols[i], JSONObject.NULL);
                    else if (type == Cursor.FIELD_TYPE_INTEGER) obj.put(cols[i], c.getLong(i));
                    else if (type == Cursor.FIELD_TYPE_FLOAT) obj.put(cols[i], c.getDouble(i));
                    else obj.put(cols[i], c.getString(i));
                }
                arr.put(obj);
            }
        }
        return arr;
    }

    private static void restoreArray(SQLiteDatabase db, String table, JSONArray arr) throws Exception {
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            ContentValues cv = new ContentValues();
            JSONArray names = obj.names();
            if (names == null) continue;
            for (int j = 0; j < names.length(); j++) {
                String k = names.getString(j);
                if (obj.isNull(k)) cv.putNull(k);
                else {
                    Object v = obj.get(k);
                    if (v instanceof Number) cv.put(k, ((Number) v).longValue());
                    else cv.put(k, String.valueOf(v));
                }
            }
            db.insert(table, null, cv);
        }
    }

    private static byte[] readFileBytes(File f) {
        try (FileInputStream fis = new FileInputStream(f);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int len;
            while ((len = fis.read(buf)) > 0) bos.write(buf, 0, len);
            return bos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
}