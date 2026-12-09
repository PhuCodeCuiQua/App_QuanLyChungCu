package com.example.quanlychungcu.core.util;

import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyFormatter {

    private static final Locale VIETNAM_LOCALE = Locale.forLanguageTag("vi-VN");

    private MoneyFormatter() {
    }

    public static String formatVnd(long amount) {
        return NumberFormat.getInstance(VIETNAM_LOCALE).format(amount) + " đ";
    }
}
