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
}
