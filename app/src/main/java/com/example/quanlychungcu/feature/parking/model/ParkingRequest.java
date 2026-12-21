package com.example.quanlychungcu.feature.parking.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

public class ParkingRequest {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";
    public static final String END_PENDING = "END_PENDING";
    public static final String ENDED = "ENDED";
    public static final String MOTORBIKE = "MOTORBIKE";
    public static final String CAR = "CAR";

    @DocumentId public String id;
    public String plate;
    public String apartmentId;
    public String vehicleType;
    public String status;
    public String reason;
    public Date submittedAt;
    public Date reviewedAt;
    public Date endedOn;
    public String endRequestId;
    public String replacementPlate;
    public String replacementType;
}
