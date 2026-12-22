package com.example.quanlychungcu.feature.invoice.ui;

import static org.junit.Assert.*;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import org.junit.Test;

public class InvoicePaymentTest {
    @Test public void onlyOutstandingInvoicesOfferPayment() {
        assertTrue(InvoicePayment.canPay(InvoiceStatus.UNPAID, 724));
        assertFalse(InvoicePayment.canPay(InvoiceStatus.PAID, 724));
        assertFalse(InvoicePayment.canPay(null, 724));
        assertFalse(InvoicePayment.canPay(InvoiceStatus.UNPAID, 0));
    }
}
