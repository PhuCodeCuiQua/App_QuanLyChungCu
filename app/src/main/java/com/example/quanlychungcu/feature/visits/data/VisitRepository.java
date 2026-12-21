package com.example.quanlychungcu.feature.visits.data;

import com.example.quanlychungcu.feature.visits.model.Visit;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.*;

import java.security.SecureRandom;
import java.util.*;

public final class VisitRepository {
    private final CollectionReference visits;

    public VisitRepository(FirebaseFirestore db) {
        visits = db.collection("visits");
    }

    public Task<List<Visit>> list(String uid, String apt, boolean admin) {
        Query query =
                admin
                        ? visits
                        : visits.whereEqualTo("createdBy", uid).whereEqualTo("apartmentId", apt);
        return query.get(Source.SERVER)
                .continueWith(
                        t -> {
                            List<Visit> result = t.getResult().toObjects(Visit.class);
                            result.sort((a, b) -> b.createdAt.compareTo(a.createdAt));
                            return result;
                        });
    }

    public Task<Visit> lookup(String id) {
        return visits.document(id)
                .get(Source.SERVER)
                .continueWith(t -> t.getResult().toObject(Visit.class));
    }

    public Task<Void> create(Visit v) {
        String code = String.format(Locale.ROOT, "%016X", new SecureRandom().nextLong());
        Map<String, Object> data = new HashMap<>();
        data.put("name", v.name);
        data.put("phone", v.phone);
        data.put("createdBy", v.createdBy);
        data.put("apartmentId", v.apartmentId);
        data.put("arrival", v.arrival);
        data.put("expires", v.expires);
        data.put("state", "READY");
        data.put("createdAt", FieldValue.serverTimestamp());
        return visits.document(code).set(data);
    }

    public Task<Void> change(String id, String state) {
        String field;
        switch (state) {
            case "INSIDE":
                field = "enteredAt";
                break;
            case "LEFT":
                field = "exitedAt";
                break;
            case "CANCELLED":
                field = "cancelledAt";
                break;
            default:
                throw new IllegalArgumentException(state);
        }
        return visits.document(id).update("state", state, field, FieldValue.serverTimestamp());
    }
}
