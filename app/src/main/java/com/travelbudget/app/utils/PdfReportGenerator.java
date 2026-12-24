package com.travelbudget.app.utils;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.travelbudget.app.data.db.AnalyticsDao;
import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.data.db.ReceiptDao;
import com.travelbudget.app.data.db.ReportDao;
import com.travelbudget.app.data.db.SettlementDao;
import com.travelbudget.app.data.db.TripDao;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.ReceiptItem;
import com.travelbudget.app.model.SettlementItem;
import com.travelbudget.app.model.Trip;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * TravelBudget - Native Android PdfDocument Closing Report Generator (A4 / Letter)
 * Saves PDF to app-private files/reports AND copies to public Documents/TravelBudget.
 *
 * @author Yash Parmar
 */
public final class PdfReportGenerator {

    public static class Options {
        public boolean includeDailySummary = true;
        public boolean includeCategoryBreakdown = true;
        public boolean includeMemberShares = true;
        public boolean includeSettlement = true;
        public boolean includeReceipts = true;
        public boolean useA4 = true; // false = Letter
    }

    public static class Result {
        public String fileName;
        public String privateFilePath;
        public long fileSizeBytes;
        public boolean savedInDocuments;
    }

    private PdfReportGenerator() {
    }

    public static Result generate(Context ctx, long tripId, Options opts) {
        TripDao tripDao = new TripDao(ctx);
        AnalyticsDao analyticsDao = new AnalyticsDao(ctx);
        ExpenseDao expenseDao = new ExpenseDao(ctx);
        SettlementDao settlementDao = new SettlementDao(ctx);
        ReceiptDao receiptDao = new ReceiptDao(ctx);
        ReportDao reportDao = new ReportDao(ctx);

        Trip trip = tripDao.getTripById(tripId);
        if (trip == null) return null;

        AnalyticsDao.TripAnalytics analytics = analyticsDao.getTripAnalytics(tripId);
        List<Member> members = trip.isGroup() ? expenseDao.getMemberSummariesForTrip(tripId) : null;
        List<SettlementItem> pending = trip.isGroup() ? settlementDao.getPendingTransfers(tripId) : null;
        List<SettlementItem> settled = trip.isGroup() ? settlementDao.getSettledHistory(tripId) : null;
        List<ReceiptItem> receipts = receiptDao.getReceiptsForTrip(tripId);

        int pageWidth = opts.useA4 ? 595 : 612;
        int pageHeight = opts.useA4 ? 842 : 792;
        int margin = 40;

        PdfDocument doc = new PdfDocument();
        PageCursor cursor = new PageCursor(doc, pageWidth, pageHeight, margin);
        cursor.startNewPage();

        // Title Banner
        cursor.drawHeader(trip);

        // 1. Daily Summary
        if (opts.includeDailySummary && !analytics.dailySpends.isEmpty()) {
            cursor.drawSectionTitle("DAILY SUMMARY");
            for (AnalyticsDao.DaySpend ds : analytics.dailySpends) {
                cursor.drawRow(ds.label, MoneyUtils.format(ds.amountPaise));
            }
            cursor.addSpace(10);
        }

        // 2. Category Breakdown
        if (opts.includeCategoryBreakdown && !analytics.categorySpends.isEmpty()) {
            cursor.drawSectionTitle("CATEGORY BREAKDOWN");
            for (AnalyticsDao.CategorySpend cs : analytics.categorySpends) {
                cursor.drawRow(cs.name, MoneyUtils.format(cs.amountPaise));
            }
            cursor.addSpace(10);
        }

        // 3. Member Contributions & Actual Shares
        if (opts.includeMemberShares && trip.isGroup() && members != null && !members.isEmpty()) {
            cursor.drawSectionTitle("MEMBER CONTRIBUTIONS & SHARES");
            for (Member m : members) {
                String left = m.getName() + " (Paid " + MoneyUtils.format(m.getPaidPaise())
                        + " · Share " + MoneyUtils.format(m.getSharePaise()) + ")";
                cursor.drawRow(left, MoneyUtils.formatSigned(m.getNetPaise()));
            }
            cursor.addSpace(10);
        }

        // 4. Final Settlement (Pending & Completed)
        if (opts.includeSettlement && trip.isGroup()) {
            cursor.drawSectionTitle("FINAL SETTLEMENT");
            if (pending != null && !pending.isEmpty()) {
                for (SettlementItem s : pending) {
                    cursor.drawRow(s.getFromName() + " → " + s.getToName() + " (Pending)",
                            MoneyUtils.format(s.getAmountPaise()));
                }
            } else {
                cursor.drawRow("Pending transfers", "All settled");
            }
            if (settled != null && !settled.isEmpty()) {
                for (SettlementItem s : settled) {
                    cursor.drawRow(s.getFromName() + " → " + s.getToName()
                                    + " (Settled · " + DateUtils.formatShortDate(s.getPaidDate()) + ")",
                            MoneyUtils.format(s.getAmountPaise()));
                }
            }
            cursor.addSpace(10);
        }

        // 5. Receipt References
        if (opts.includeReceipts && !receipts.isEmpty()) {
            cursor.drawSectionTitle("RECEIPT REFERENCES (" + receipts.size() + " BILLS LINKED)");
            for (ReceiptItem r : receipts) {
                String fileName = new File(r.getFilePath()).getName();
                String left = r.getCategoryName() + " · " + DateUtils.formatShortDate(r.getDateTime()) + " (" + fileName + ")";
                cursor.drawRow(left, MoneyUtils.format(r.getAmountPaise()));
            }
        }

        cursor.finishCurrentPage();

        // Save to app-private files/reports/
        String safeName = trip.getName().replaceAll("[^a-zA-Z0-9]+", "_");
        if (safeName.isEmpty()) safeName = "Trip";
        String fileName = safeName + "_Report_" + System.currentTimeMillis() + ".pdf";

        File dir = new File(ctx.getFilesDir(), "reports");
        if (!dir.exists()) dir.mkdirs();
        File outFile = new File(dir, fileName);

        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            doc.writeTo(fos);
        } catch (Exception e) {
            doc.close();
            return null;
        }
        doc.close();

        boolean copiedToDocs = copyToPublicDocuments(ctx, outFile, fileName);
        reportDao.insertReport(tripId, fileName, outFile.getAbsolutePath(), trip.getSpentPaise());

        Result res = new Result();
        res.fileName = fileName;
        res.privateFilePath = outFile.getAbsolutePath();
        res.fileSizeBytes = outFile.length();
        res.savedInDocuments = copiedToDocs;
        return res;
    }

    private static boolean copyToPublicDocuments(Context ctx, File srcFile, String fileName) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/TravelBudget");
                Uri uri = ctx.getContentResolver().insert(MediaStore.Files.getContentUri("external"), cv);
                if (uri == null) return false;
                try (InputStream in = new FileInputStream(srcFile);
                     OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
                    if (out == null) return false;
                    byte[] buf = new byte[4096];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                }
                return true;
            } else {
                File docsDir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
                if (docsDir == null) return false;
                if (!docsDir.exists()) docsDir.mkdirs();
                File dest = new File(docsDir, fileName);
                try (InputStream in = new FileInputStream(srcFile);
                     OutputStream out = new FileOutputStream(dest)) {
                    byte[] buf = new byte[4096];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                }
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static void openPdf(Context ctx, String filePath) {
        try {
            File f = new File(filePath);
            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", f);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(intent, "Open PDF Report"));
        } catch (Exception e) {
            Toast.makeText(ctx, "No PDF viewer app installed.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void sharePdf(Context ctx, String filePath, boolean preferWhatsApp) {
        try {
            File f = new File(filePath);
            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", f);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_SUBJECT, "TravelBudget Trip Report");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            if (preferWhatsApp) {
                intent.setPackage("com.whatsapp");
                try {
                    ctx.startActivity(intent);
                    return;
                } catch (Exception ignored) {
                    intent.setPackage(null);
                }
            }
            ctx.startActivity(Intent.createChooser(intent, "Share PDF Report"));
        } catch (Exception e) {
            Toast.makeText(ctx, "Unable to share report.", Toast.LENGTH_SHORT).show();
        }
    }

    private static class PageCursor {
        final PdfDocument doc;
        final int w, h, margin;
        final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint secPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint rowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint valPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint linePaint = new Paint();
        final Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PdfDocument.Page page;
        Canvas canvas;
        int pageNum = 0;
        int y = 0;

        PageCursor(PdfDocument doc, int w, int h, int margin) {
            this.doc = doc;
            this.w = w;
            this.h = h;
            this.margin = margin;

            titlePaint.setColor(Color.parseColor("#0F2A5F"));
            titlePaint.setTextSize(20f);
            titlePaint.setFakeBoldText(true);

            subPaint.setColor(Color.parseColor("#475569"));
            subPaint.setTextSize(11f);

            secPaint.setColor(Color.parseColor("#2563EB"));
            secPaint.setTextSize(12f);
            secPaint.setFakeBoldText(true);

            rowPaint.setColor(Color.parseColor("#0B1220"));
            rowPaint.setTextSize(11f);

            valPaint.setColor(Color.parseColor("#0B1220"));
            valPaint.setTextSize(11f);
            valPaint.setFakeBoldText(true);
            valPaint.setTextAlign(Paint.Align.RIGHT);

            linePaint.setColor(Color.parseColor("#E2E8F0"));
            linePaint.setStrokeWidth(1f);

            footerPaint.setColor(Color.parseColor("#64748B"));
            footerPaint.setTextSize(9.5f);
        }

        void startNewPage() {
            pageNum++;
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(w, h, pageNum).create();
            page = doc.startPage(info);
            canvas = page.getCanvas();
            canvas.drawColor(Color.WHITE);
            y = margin + 12;
        }

        void ensureSpace(int needed) {
            if (y + needed > h - margin - 28) {
                finishCurrentPage();
                startNewPage();
            }
        }

        void drawHeader(Trip trip) {
            canvas.drawText(trip.getName(), margin, y, titlePaint);
            y += 18;
            String meta = trip.getDestination() + " · "
                    + DateUtils.formatDateRange(trip.getStartDate(), trip.getEndDate())
                    + " · " + trip.getDurationDays() + " days";
            if (trip.isGroup()) meta += " · " + trip.getMemberCount() + " members";
            canvas.drawText(meta, margin, y, subPaint);
            y += 20;

            canvas.drawText("Total Expenses: " + MoneyUtils.format(trip.getSpentPaise())
                    + "   |   Budget: " + MoneyUtils.format(trip.getEffectiveTotalBudgetPaise()), margin, y, valPaint.getTextAlign() == Paint.Align.RIGHT ? secPaint : secPaint);
            y += 12;
            canvas.drawLine(margin, y, w - margin, y, linePaint);
            y += 18;
        }

        void drawSectionTitle(String title) {
            ensureSpace(36);
            canvas.drawText(title, margin, y, secPaint);
            y += 8;
            canvas.drawLine(margin, y, w - margin, y, linePaint);
            y += 16;
        }

        void drawRow(String left, String right) {
            ensureSpace(20);
            String clipped = left.length() > 54 ? left.substring(0, 51) + "..." : left;
            canvas.drawText(clipped, margin, y, rowPaint);
            canvas.drawText(right, w - margin, y, valPaint);
            y += 18;
        }

        void addSpace(int px) {
            y += px;
        }

        void finishCurrentPage() {
            if (page != null) {
                canvas.drawLine(margin, h - margin - 14, w - margin, h - margin - 14, linePaint);
                canvas.drawText("Generated with TravelBudget · Built by Yash Parmar",
                        margin, h - margin, footerPaint);
                canvas.drawText("Page " + pageNum, w - margin - 35, h - margin, footerPaint);
                doc.finishPage(page);
                page = null;
            }
        }
    }
}