package com.example.quanlychungcu.core.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class MoneyFormatterTest {

    @Test
    public void formatVnd_formatsGroupedVietnameseCurrency() {
        assertEquals("1.234.567 đ", MoneyFormatter.formatVnd(1234567L));
    }

    @Test
    public void formatVnd_zeroReturnsZeroDong() {
        assertEquals("0 đ", MoneyFormatter.formatVnd(0L));
    }

    @Test
    public void formatVnd_largeLimitIsSupported() {
        assertEquals("400.000.000 đ", MoneyFormatter.formatVnd(400000000L));
    }
}
