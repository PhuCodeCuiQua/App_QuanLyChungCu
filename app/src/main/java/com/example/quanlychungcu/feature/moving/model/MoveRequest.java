package com.example.quanlychungcu.feature.moving.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

public final class MoveRequest {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    @DocumentId public String id;
    public String apartmentId;
    public String status;
    public String reason;
    public Date startAt;
    public String direction;
    public String assets;
    public String carrier;
    public String plate;
    public String contactName;
    public String contactPhone;

    public static String phone(String input) {
        String number = input.replaceAll("[ .()-]", "");
        return number.startsWith("+84") ? "0" + number.substring(3) : number;
    }

    public static boolean validPhone(String number) {
        return number.matches("0[1-9][0-9]{8,9}");
    }
}
