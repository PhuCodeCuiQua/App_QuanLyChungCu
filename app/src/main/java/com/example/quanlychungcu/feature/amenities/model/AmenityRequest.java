package com.example.quanlychungcu.feature.amenities.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

public final class AmenityRequest {
    public static final String COMMUNITY = "COMMUNITY";
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    @DocumentId public String id;
    public String apartmentId;
    public String amenity;
    public String status;
    public String reason;
    public Date startAt;
}
