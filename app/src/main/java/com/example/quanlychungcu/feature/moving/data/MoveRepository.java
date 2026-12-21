package com.example.quanlychungcu.feature.moving.data;

import com.example.quanlychungcu.feature.moving.model.MoveRequest;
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

public final class MoveRepository {
    public enum Outcome { SAVED, BOOKED, CHANGED, EXPIRED }
    private final FirebaseFirestore firestore;

    public MoveRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    public Task<List<MoveRequest>> list(String apartment, boolean onlyPending) {
        Query query = firestore.collection("moveRequests");
        if (apartment != null) query = query.whereEqualTo("apartmentId", apartment);
        if (onlyPending) query = query.whereEqualTo("status", MoveRequest.PENDING);
        return query.orderBy("startAt", onlyPending ? Query.Direction.ASCENDING : Query.Direction.DESCENDING)
                .limit(50).get(Source.SERVER).onSuccessTask(result ->
                        com.google.android.gms.tasks.Tasks.forResult(result.toObjects(MoveRequest.class)));
    }

    public Task<Void> submit(String apartment, String uid, MoveRequest request) {
        Date startAt = request.startAt;
        String key = Long.toString(startAt.getTime());
        Map<String, Object> data = new HashMap<>();
        data.put("apartmentId", apartment);
        data.put("createdBy", uid);
        data.put("startAt", startAt);
        data.put("direction", request.direction);
        data.put("assets", request.assets);
        data.put("carrier", request.carrier);
        data.put("plate", request.plate);
        data.put("contactName", request.contactName);
        data.put("contactPhone", request.contactPhone);
        data.put("status", MoveRequest.PENDING);
        data.put("reason", null);
        data.put("reviewedAt", null);
        data.put("reviewedBy", null);
        data.put("createdAt", FieldValue.serverTimestamp());
        return firestore.collection("moveRequests").document(apartment + "_" + key).set(data);
    }

    public Task<Outcome> review(MoveRequest entry, String uid, boolean approve, String reason) {
        DocumentReference request = firestore.collection("moveRequests").document(entry.id);
        return firestore.runTransaction(transaction -> {
            DocumentSnapshot current = transaction.get(request);
            if (!current.exists() || !MoveRequest.PENDING.equals(current.getString("status"))) {
                return Outcome.CHANGED;
            }
            if (approve) {
                Date time = current.getDate("startAt");
                if (time == null || !time.after(new Date())) return Outcome.EXPIRED;
                DocumentReference slot = firestore.collection("approvedMoveSlots")
                        .document(Long.toString(time.getTime()));
                if (transaction.get(slot).exists()) return Outcome.BOOKED;
                Map<String, Object> reservation = new HashMap<>();
                reservation.put("requestId", entry.id);
                transaction.set(slot, reservation);
            }
            Map<String, Object> update = new HashMap<>();
            update.put("status", approve ? MoveRequest.APPROVED : MoveRequest.REJECTED);
            update.put("reason", approve ? null : reason);
            update.put("reviewedAt", FieldValue.serverTimestamp());
            update.put("reviewedBy", uid);
            transaction.update(request, update);
            return Outcome.SAVED;
        });
    }
}
