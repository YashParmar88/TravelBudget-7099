package com.travelbudget.app;

import com.travelbudget.app.data.db.ExpenseDao;
import com.travelbudget.app.utils.MoneyUtils;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * TravelBudget - Automated QA Verification for Part 1 Sample Data & Rounding
 * @author Yash Parmar
 */
public class SampleMathTest {

    @Test
    public void verifyIndianMoneyAndPaisePrecision() {
        assertEquals("₹1,24,580", MoneyUtils.format(12458000L));
        assertEquals("+₹7,925", MoneyUtils.formatSigned(792500L));
        assertEquals("−₹5,775", MoneyUtils.formatSigned(-577500L));
        assertEquals(85050L, MoneyUtils.parseToPaise("850.50"));
    }

    @Test
    public void verifyEqualSplitPaiseRounding() {
        // ₹100 divided among 3 -> 3334 + 3333 + 3333 = 10000 paise exactly
        List<ExpenseDao.ParticipantShare> shares =
                ExpenseDao.buildEqualShares(10000L, Arrays.asList(1L, 2L, 3L));
        assertEquals(3334L, shares.get(0).sharePaise);
        assertEquals(3333L, shares.get(1).sharePaise);
        assertEquals(3333L, shares.get(2).sharePaise);
        long sum = shares.get(0).sharePaise + shares.get(1).sharePaise + shares.get(2).sharePaise;
        assertEquals(10000L, sum);
    }

    @Test
    public void verifyManaliSampleBalancesAndProjection() {
        long rahulPaid = 1850000L;
        long priyaPaid = 1200000L;
        long amitPaid = 700000L;
        long nehaPaid = 480000L;
        long total = rahulPaid + priyaPaid + amitPaid + nehaPaid; // 42,300 INR
        assertEquals(4230000L, total);

        long eachShare = total / 4L; // 10,575 INR
        assertEquals(1057500L, eachShare);

        long rahulNet = rahulPaid - eachShare; // +7,925
        long priyaNet = priyaPaid - eachShare; // +1,425
        long amitNet = amitPaid - eachShare;   // -3,575
        long nehaNet = nehaPaid - eachShare;   // -5,775

        assertEquals(792500L, rahulNet);
        assertEquals(142500L, priyaNet);
        assertEquals(-357500L, amitNet);
        assertEquals(-577500L, nehaNet);
        assertEquals(0L, rahulNet + priyaNet + amitNet + nehaNet);

        // Greedy transfers: Neha->Rahul 5775, Amit->Rahul 2150, Amit->Priya 1425
        long nehaToRahul = Math.min(-nehaNet, rahulNet);
        long rahulRem = rahulNet - nehaToRahul;
        long amitToRahul = Math.min(-amitNet, rahulRem);
        long amitRem = -amitNet - amitToRahul;
        long amitToPriya = Math.min(amitRem, priyaNet);

        assertEquals(577500L, nehaToRahul);
        assertEquals(215000L, amitToRahul);
        assertEquals(142500L, amitToPriya);

        // Day 4 of 6 projection check: (42,300 / 4) * 6 = 63,450
        long dailyAvg = total / 4L;
        long projected = dailyAvg * 6L;
        assertEquals(6345000L, projected);
    }
}