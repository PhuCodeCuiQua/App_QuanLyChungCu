package com.example.quanlychungcu.feature.hotline.model;

public final class Hotline {
    private Hotline() {}

    public static String normalize(String input) {
        String number = input.trim().replaceAll("[ .()-]", "");
        return number.startsWith("+84") ? "0" + number.substring(3) : number;
    }

    public static boolean valid(String number) {
        return number != null && number.matches("0[1-9][0-9]{8,9}|1[89]00[0-9]{4,6}");
    }
}
