package com.example.quanlychungcu.feature.cards.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

public final class CardRequest {
    public static final String NEW = "NEW";
    public static final String REPLACEMENT = "REPLACEMENT";
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    @DocumentId public String id;
    public String apartmentId;
    public String residentName;
    public String type;
    public String status;
    public String reason;
    public String replacementReason;
    public Date createdAt;
}
