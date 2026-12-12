package com.travelbudget.app.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.travelbudget.app.data.db.DbContract.Members;
import com.travelbudget.app.data.db.DbContract.Settlements;
import com.travelbudget.app.model.Member;
import com.travelbudget.app.model.SettlementItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TravelBudget - Group Settlement DAO & Greedy Minimum-Transactions Engine
 * @author Yash Parmar
 */
public class SettlementDao {

    private static class Node {
        final long memberId;
        final String name;
        long amount; // positive remaining

        Node(long memberId, String name, long amount) {
            this.memberId = memberId;
            this.name = name;
            this.amount = amount;
        }
    }

    private final DatabaseHelper dbHelper;
    private final ExpenseDao expenseDao;

    public SettlementDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.expenseDao = new ExpenseDao(context);
    }

    public long recordPayment(long tripId, long fromMemberId, long toMemberId,
                              long amountPaise, String method) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Settlements.COL_TRIP_ID, tripId);
        cv.put(Settlements.COL_FROM_MEMBER_ID, fromMemberId);
        cv.put(Settlements.COL_TO_MEMBER_ID, toMemberId);
        cv.put(Settlements.COL_AMOUNT_DUE, amountPaise);
        cv.put(Settlements.COL_AMOUNT_PAID, amountPaise);
        cv.put(Settlements.COL_STATUS, "settled");
        cv.put(Settlements.COL_METHOD, method);
        cv.put(Settlements.COL_PAID_DATE, System.currentTimeMillis());
        return db.insert(Settlements.TABLE, null, cv);
    }

    /**
     * Undo a settled payment (removes recorded payment so pending transfer reappears)
     */
    public void undoSettledPayment(long settlementId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(Settlements.TABLE, Settlements.COL_ID + " = ?",
                new String[]{String.valueOf(settlementId)});
    }

    public List<SettlementItem> getSettledHistory(long tripId) {
        List<SettlementItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT s.*, fm." + Members.COL_NAME + " AS from_name, tm." + Members.COL_NAME + " AS to_name "
                + "FROM " + Settlements.TABLE + " s "
                + "INNER JOIN " + Members.TABLE + " fm ON s." + Settlements.COL_FROM_MEMBER_ID + " = fm." + Members.COL_ID + " "
                + "INNER JOIN " + Members.TABLE + " tm ON s." + Settlements.COL_TO_MEMBER_ID + " = tm." + Members.COL_ID + " "
                + "WHERE s." + Settlements.COL_TRIP_ID + " = ? AND s." + Settlements.COL_STATUS + " = 'settled' "
                + "ORDER BY s." + Settlements.COL_PAID_DATE + " DESC, s." + Settlements.COL_ID + " DESC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(tripId)})) {
            while (c.moveToNext()) {
                SettlementItem item = new SettlementItem(
                        c.getLong(c.getColumnIndexOrThrow(Settlements.COL_ID)),
                        c.getLong(c.getColumnIndexOrThrow(Settlements.COL_TRIP_ID)),
                        c.getLong(c.getColumnIndexOrThrow(Settlements.COL_FROM_MEMBER_ID)),
                        c.getString(c.getColumnIndexOrThrow("from_name")),
                        c.getLong(c.getColumnIndexOrThrow(Settlements.COL_TO_MEMBER_ID)),
                        c.getString(c.getColumnIndexOrThrow("to_name")),
                        c.getLong(c.getColumnIndexOrThrow(Settlements.COL_AMOUNT_PAID)),
                        "settled",
                        c.getString(c.getColumnIndexOrThrow(Settlements.COL_METHOD)),
                        c.getLong(c.getColumnIndexOrThrow(Settlements.COL_PAID_DATE))
                );
                list.add(item);
            }
        }
        return list;
    }

    /**
     * Computes remaining pending transfers using Greedy Minimum-Transactions algorithm
     * (Accounts for all expenses + already recorded settled/partial payments)
     */
    public List<SettlementItem> getPendingTransfers(long tripId) {
        List<Member> members = expenseDao.getMemberSummariesForTrip(tripId);
        List<SettlementItem> settledList = getSettledHistory(tripId);

        Map<Long, Long> effectiveNet = new HashMap<>();
        Map<Long, String> names = new HashMap<>();
        for (Member m : members) {
            effectiveNet.put(m.getId(), m.getNetPaise());
            names.put(m.getId(), m.getName());
        }

        // Apply recorded payments
        for (SettlementItem s : settledList) {
            long fromNet = effectiveNet.containsKey(s.getFromMemberId()) ? effectiveNet.get(s.getFromMemberId()) : 0L;
            long toNet = effectiveNet.containsKey(s.getToMemberId()) ? effectiveNet.get(s.getToMemberId()) : 0L;
            effectiveNet.put(s.getFromMemberId(), fromNet + s.getAmountPaise());
            effectiveNet.put(s.getToMemberId(), toNet - s.getAmountPaise());
        }

        List<Node> debtors = new ArrayList<>();
        List<Node> creditors = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : effectiveNet.entrySet()) {
            long net = entry.getValue();
            String nm = names.get(entry.getKey());
            if (net < 0) {
                debtors.add(new Node(entry.getKey(), nm, -net));
            } else if (net > 0) {
                creditors.add(new Node(entry.getKey(), nm, net));
            }
        }

        List<SettlementItem> result = new ArrayList<>();
        while (!debtors.isEmpty() && !creditors.isEmpty()) {
            // Always match biggest debtor with biggest creditor
            Collections.sort(debtors, (a, b) -> Long.compare(b.amount, a.amount));
            Collections.sort(creditors, (a, b) -> Long.compare(b.amount, a.amount));

            Node debtor = debtors.get(0);
            Node creditor = creditors.get(0);
            long transfer = Math.min(debtor.amount, creditor.amount);

            if (transfer > 0) {
                result.add(new SettlementItem(
                        0L, tripId,
                        debtor.memberId, debtor.name,
                        creditor.memberId, creditor.name,
                        transfer, "pending", "", 0L
                ));
            }

            debtor.amount -= transfer;
            creditor.amount -= transfer;
            if (debtor.amount <= 0) debtors.remove(0);
            if (creditor.amount <= 0) creditors.remove(0);
        }
        return result;
    }
}