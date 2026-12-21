package com.example.quanlychungcu.feature.amenities.data;

import com.example.quanlychungcu.feature.amenities.model.AmenityRequest;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AmenityRepository {
    public enum Outcome { SAVED, BOOKED, CHANGED, EXPIRED }
    private final FirebaseFirestore firestore;

    public AmenityRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    private DocumentReference hours(boolean pool) {
        return firestore.collection("amenityHours").document(pool ? "pool" : "gym");
    }

    public com.google.firebase.firestore.ListenerRegistration watchHours(boolean pool,
            com.google.firebase.firestore.EventListener<DocumentSnapshot> listener) {
        return hours(pool).addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE, listener);
    }

    public Task<Void> saveHours(boolean pool, String open, String close) {
        Map<String, String> data = new HashMap<>();
        data.put("open", open);
        data.put("close", close);
        return firestore.runTransaction(transaction -> {
            transaction.set(hours(pool), data);
            return null;
        });
    }

    public Task<List<AmenityRequest>> list(String apartment, boolean onlyPending) {
        Query query = firestore.collection("amenityRequests");
        if (apartment != null) query = query.whereEqualTo("apartmentId", apartment);
        if (onlyPending) query = query.whereEqualTo("status", AmenityRequest.PENDING);
        return query.orderBy("startAt", onlyPending ? Query.Direction.ASCENDING : Query.Direction.DESCENDING)
                .limit(50).get(Source.SERVER).onSuccessTask(result ->
                        com.google.android.gms.tasks.Tasks.forResult(result.toObjects(AmenityRequest.class)));
    }

    public Task<Void> submit(String apartment, String uid, String amenity, Date startAt) {
        String key = amenity + "_" + startAt.getTime();
        Map<String, Object> data = new HashMap<>();
        data.put("apartmentId", apartment);
        data.put("createdBy", uid);
        data.put("amenity", amenity);
        data.put("startAt", startAt);
        data.put("status", AmenityRequest.PENDING);
        data.put("reason", null);
        data.put("reviewedAt", null);
        data.put("reviewedBy", null);
        data.put("createdAt", FieldValue.serverTimestamp());
        return firestore.collection("amenityRequests").document(apartment + "_" + key).set(data);
    }

    public Task<Outcome> review(AmenityRequest entry, String uid, boolean approve, String reason) {
        DocumentReference request = firestore.collection("amenityRequests").document(entry.id);
        return firestore.runTransaction(transaction -> {
            DocumentSnapshot current = transaction.get(request);
            if (!current.exists() || !AmenityRequest.PENDING.equals(current.getString("status"))) {
                return Outcome.CHANGED;
            }
            if (approve) {
                if (!AmenityRequest.COMMUNITY.equals(current.getString("amenity"))) return Outcome.CHANGED;
                Date time = current.getDate("startAt");
                if (time == null || !time.after(new Date())) return Outcome.EXPIRED;
                DocumentReference slot = firestore.collection("approvedAmenitySlots")
                        .document(current.getString("amenity") + "_" + time.getTime());
                if (transaction.get(slot).exists()) return Outcome.BOOKED;
                Map<String, Object> reservation = new HashMap<>();
                reservation.put("requestId", entry.id);
                transaction.set(slot, reservation);
            }
            Map<String, Object> update = new HashMap<>();
            update.put("status", approve ? AmenityRequest.APPROVED : AmenityRequest.REJECTED);
            update.put("reason", approve ? null : reason);
            update.put("reviewedAt", FieldValue.serverTimestamp());
            update.put("reviewedBy", uid);
            transaction.update(request, update);
            return Outcome.SAVED;
        });
    }
}
