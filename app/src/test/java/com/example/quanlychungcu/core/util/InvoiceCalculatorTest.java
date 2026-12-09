package com.example.quanlychungcu.core.util;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class InvoiceCalculatorTest {

    @Test
    public void calculateTotal_sumsAllFourFees() {
        assertEquals(850000L, InvoiceCalculator.calculateTotal(
                500000L, 100000L, 200000L, 50000L));
    }

    @Test
    public void isValidInvoiceAmounts_acceptsValidInvoice() {
        assertTrue(InvoiceCalculator.isValidInvoiceAmounts(
                500000L, 100000L, 200000L, 50000L, 850000L));
    }

    @Test
    public void isValidInvoiceAmounts_rejectsWrongTotal() {
        assertFalse(InvoiceCalculator.isValidInvoiceAmounts(
                500000L, 100000L, 200000L, 50000L, 849999L));
    }

    @Test
    public void isValidInvoiceAmounts_rejectsZeroTotal() {
        assertFalse(InvoiceCalculator.isValidInvoiceAmounts(0L, 0L, 0L, 0L, 0L));
    }

    @Test
    public void isValidInvoiceAmounts_rejectsNegativeAndOverLimitFees() {
        assertFalse(InvoiceCalculator.isValidInvoiceAmounts(
                -1L, 100000L, 200000L, 50000L, 349999L));
        assertFalse(InvoiceCalculator.isValidInvoiceAmounts(
                100000001L, 0L, 0L, 0L, 100000001L));
    }
}
