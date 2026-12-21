package com.example.quanlychungcu.feature.cards.data;

import com.example.quanlychungcu.feature.cards.model.CardRequest;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CardRequestRepository {
    public enum Outcome { SAVED, CHANGED }
    private final FirebaseFirestore firestore;

    public CardRequestRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    public Task<List<CardRequest>> list(String uid, boolean onlyPending) {
        Query query = firestore.collection("residentCardRequests");
        if (uid != null) query = query.whereEqualTo("createdBy", uid);
        if (onlyPending) query = query.whereEqualTo("status", CardRequest.PENDING);
        return query.orderBy("createdAt", onlyPending ? Query.Direction.ASCENDING : Query.Direction.DESCENDING)
                .limit(50).get(Source.SERVER).onSuccessTask(result ->
                        com.google.android.gms.tasks.Tasks.forResult(result.toObjects(CardRequest.class)));
    }

    public Task<Void> submit(String apartment, String uid, String residentName, String type,
                             String replacementReason) {
        Map<String, Object> data = new HashMap<>();
        data.put("apartmentId", apartment);
        data.put("createdBy", uid);
        data.put("residentName", residentName);
        data.put("type", type);
        data.put("replacementReason", replacementReason);
        data.put("status", CardRequest.PENDING);
        data.put("reason", null);
        data.put("reviewedAt", null);
        data.put("reviewedBy", null);
        data.put("createdAt", FieldValue.serverTimestamp());
        return firestore.collection("residentCardRequests").document().set(data);
    }

    public Task<Outcome> review(CardRequest entry, String uid, boolean approve, String reason) {
        DocumentReference request = firestore.collection("residentCardRequests").document(entry.id);
        return firestore.runTransaction(transaction -> {
            DocumentSnapshot current = transaction.get(request);
            if (!current.exists() || !CardRequest.PENDING.equals(current.getString("status"))) {
                return Outcome.CHANGED;
            }
            Map<String, Object> update = new HashMap<>();
            update.put("status", approve ? CardRequest.APPROVED : CardRequest.REJECTED);
            update.put("reason", approve ? null : reason);
            update.put("reviewedAt", FieldValue.serverTimestamp());
            update.put("reviewedBy", uid);
            transaction.update(request, update);
            return Outcome.SAVED;
        });
    }
}
