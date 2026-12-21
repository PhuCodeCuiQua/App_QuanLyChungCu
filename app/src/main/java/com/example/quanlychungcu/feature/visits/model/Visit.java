package com.example.quanlychungcu.feature.visits.model;

import com.google.firebase.firestore.DocumentId;
import java.util.Date;

public final class Visit {
    @DocumentId public String id;
    public String name, phone, apartmentId, createdBy, state;
    public Date arrival, expires, enteredAt, exitedAt, cancelledAt, createdAt;
}
