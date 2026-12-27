package com.travelbudget.app.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.model.Expense;
import com.travelbudget.app.model.SettlementItem;
import com.travelbudget.app.model.Trip;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * TravelBudget - CSV, PDF & JSON Data Export Utility
 * @author Yash Parmar
 */
public final class ExportManager {

    private ExportManager() {
    }

    public static void exportAndShare(Context ctx, String format, long singleTripId,
                                      boolean includeSettlements) {
        TripDao tripDao = new TripDao(ctx);
        ExpenseDao expenseDao = new ExpenseDao(ctx);
        SettlementDao settlementDao = new SettlementDao(ctx);

        List<Trip> targetTrips = new ArrayList<>();
        if (singleTripId > 0) {
            Trip t = tripDao.getTripById(singleTripId);
            if (t != null) targetTrips.add(t);
        } else {
            targetTrips.addAll(tripDao.getAllTrips(false));
        }

        if (targetTrips.isEmpty()) {
            Toast.makeText(ctx, "No trips to export", Toast.LENGTH_SHORT).show();
            return;
        }

        if ("PDF".equalsIgnoreCase(format)) {
            long tripForPdf = targetTrips.get(0).getId();
            PdfReportGenerator.Options opts = new PdfReportGenerator.Options();
            opts.includeSettlement = includeSettlements;
            PdfReportGenerator.Result res = PdfReportGenerator.generate(ctx, tripForPdf, opts);
            if (res != null) {
                PdfReportGenerator.sharePdf(ctx, res.privateFilePath, false);
            } else {
                Toast.makeText(ctx, "PDF export failed", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        try {
            File dir = new File(ctx.getFilesDir(), "exports");
            if (!dir.exists()) dir.mkdirs();

            File outFile;
            String mime;
            if ("JSON".equalsIgnoreCase(format)) {
                outFile = new File(dir, "TravelBudget_Export_" + System.currentTimeMillis() + ".json");
                mime = "application/json";
                String jsonStr = buildJson(targetTrips, expenseDao, settlementDao, includeSettlements);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(jsonStr.getBytes(StandardCharsets.UTF_8));
                }
            } else {
                outFile = new File(dir, "TravelBudget_Export_" + System.currentTimeMillis() + ".csv");
                mime = "text/csv";
                String csvStr = buildCsv(targetTrips, expenseDao, settlementDao, includeSettlements);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(csvStr.getBytes(StandardCharsets.UTF_8));
                }
            }

            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", outFile);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mime);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(intent, "Export & share (" + format + ")"));
        } catch (Exception e) {
            Toast.makeText(ctx, "Export failed", Toast.LENGTH_SHORT).show();
        }
    }

    private static String buildCsv(List<Trip> trips, ExpenseDao expenseDao,
                                   SettlementDao settlementDao, boolean includeSettlements) {
        StringBuilder sb = new StringBuilder();
        sb.append("Trip,Destination,Date,Time,Category,Amount(INR),Payment,Payer,Split,Place,Notes\n");

        for (Trip t : trips) {
            List<Expense> expenses = expenseDao.getExpensesForTrip(t.getId());
            for (Expense e : expenses) {
                sb.append(csvSafe(t.getName())).append(',')
                        .append(csvSafe(t.getDestination())).append(',')
                        .append(csvSafe(DateUtils.formatDate(e.getDateTime()))).append(',')
                        .append(csvSafe(DateUtils.formatTime(e.getDateTime()))).append(',')
                        .append(csvSafe(e.getCategoryName())).append(',')
                        .append(MoneyUtils.paiseToInputString(e.getAmountPaise())).append(',')
                        .append(csvSafe(e.getPaymentMethod())).append(',')
                        .append(csvSafe(e.getPayerName())).append(',')
                        .append(csvSafe(e.getSplitType())).append(',')
                        .append(csvSafe(e.getPlace())).append(',')
                        .append(csvSafe(e.getNotes())).append('\n');
            }
        }

        if (includeSettlements) {
            sb.append("\nSettlements\nTrip,From,To,Amount(INR),Status\n");
            for (Trip t : trips) {
                if (!t.isGroup()) continue;
                for (SettlementItem s : settlementDao.getPendingTransfers(t.getId())) {
                    sb.append(csvSafe(t.getName())).append(',')
                            .append(csvSafe(s.getFromName())).append(',')
                            .append(csvSafe(s.getToName())).append(',')
                            .append(MoneyUtils.paiseToInputString(s.getAmountPaise())).append(",Pending\n");
                }
                for (SettlementItem s : settlementDao.getSettledHistory(t.getId())) {
                    sb.append(csvSafe(t.getName())).append(',')
                            .append(csvSafe(s.getFromName())).append(',')
                            .append(csvSafe(s.getToName())).append(',')
                            .append(MoneyUtils.paiseToInputString(s.getAmountPaise())).append(",Settled\n");
                }
            }
        }
        return sb.toString();
    }

    private static String buildJson(List<Trip> trips, ExpenseDao expenseDao,
                                    SettlementDao settlementDao, boolean includeSettlements) throws Exception {
        JSONObject root = new JSONObject();
        root.put("exported_by", "TravelBudget · Yash Parmar");
        root.put("exported_at", DateUtils.formatFullDateTime(System.currentTimeMillis()));
        JSONArray tripArr = new JSONArray();

        for (Trip t : trips) {
            JSONObject tObj = new JSONObject();
            tObj.put("name", t.getName());
            tObj.put("destination", t.getDestination());
            tObj.put("type", t.getType());
            tObj.put("spent_inr", MoneyUtils.paiseToInputString(t.getSpentPaise()));

            JSONArray expArr = new JSONArray();
            for (Expense e : expenseDao.getExpensesForTrip(t.getId())) {
                JSONObject eObj = new JSONObject();
                eObj.put("category", e.getCategoryName());
                eObj.put("amount_inr", MoneyUtils.paiseToInputString(e.getAmountPaise()));
                eObj.put("date", DateUtils.formatDate(e.getDateTime()));
                eObj.put("time", DateUtils.formatTime(e.getDateTime()));
                eObj.put("payment", e.getPaymentMethod());
                eObj.put("place", e.getPlace());
                eObj.put("notes", e.getNotes());
                expArr.put(eObj);
            }
            tObj.put("expenses", expArr);

            if (includeSettlements && t.isGroup()) {
                JSONArray setArr = new JSONArray();
                for (SettlementItem s : settlementDao.getPendingTransfers(t.getId())) {
                    JSONObject sObj = new JSONObject();
                    sObj.put("from", s.getFromName());
                    sObj.put("to", s.getToName());
                    sObj.put("amount_inr", MoneyUtils.paiseToInputString(s.getAmountPaise()));
                    sObj.put("status", "pending");
                    setArr.put(sObj);
                }
                tObj.put("pending_settlements", setArr);
            }
            tripArr.put(tObj);
        }
        root.put("trips", tripArr);
        return root.toString(2);
    }

    private static String csvSafe(String val) {
        if (val == null) return "";
        String clean = val.replace("\"", "\"\"");
        if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
            return "\"" + clean + "\"";
        }
        return clean;
    }
}