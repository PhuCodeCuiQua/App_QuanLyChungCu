package com.example.quanlychungcu.core.util;

import com.example.quanlychungcu.core.model.Limits;

public final class InvoiceCalculator {

    private InvoiceCalculator() {
    }

    public static long calculateTotal(long electricityVnd, long waterVnd,
                                      long serviceVnd, long parkingVnd) {
        return electricityVnd + waterVnd + serviceVnd + parkingVnd;
    }

    public static boolean isValidAmount(long amount) {
        return amount >= 0 && amount <= Limits.MAX_FEE_VND;
    }

    public static boolean isValidInvoiceAmounts(long electricityVnd, long waterVnd,
                                                long serviceVnd, long parkingVnd,
                                                long totalVnd) {
        long calculatedTotal = calculateTotal(electricityVnd, waterVnd,
                serviceVnd, parkingVnd);
        return isValidAmount(electricityVnd)
                && isValidAmount(waterVnd)
                && isValidAmount(serviceVnd)
                && isValidAmount(parkingVnd)
                && calculatedTotal > 0
                && totalVnd == calculatedTotal;
    }
}
