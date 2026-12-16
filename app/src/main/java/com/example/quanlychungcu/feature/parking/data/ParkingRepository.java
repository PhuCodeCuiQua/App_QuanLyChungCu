package com.example.quanlychungcu.feature.parking.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.feature.parking.model.ParkingRequest;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ParkingRepository {
    public static final String PLATE_IN_USE = "PLATE_IN_USE";
    public static final String ALREADY_REVIEWED = "ALREADY_REVIEWED";
    private final FirebaseFirestore firestore;

    public ParkingRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    public void list(String apartmentId, String plate, DataCallback<List<ParkingRequest>> callback) {
        Query query = firestore.collection("parkingRequests");
        if (apartmentId != null) {
            query = query.whereEqualTo("apartmentId", apartmentId);
        } else if (plate != null) {
            query = query.whereEqualTo("plate", plate);
        } else {
            query = query.whereEqualTo("status", ParkingRequest.PENDING);
        }
        query.limit(50).get()
                .addOnSuccessListener(result -> callback.onSuccess(result.toObjects(ParkingRequest.class)))
                .addOnFailureListener(error -> callback.onError(""));
    }

    public void submit(String apartmentId, String uid, String plate, String type,
                       DataCallback<Void> callback) {
        Map<String, Object> request = new HashMap<>();
        request.put("apartmentId", apartmentId);
        request.put("createdBy", uid);
        request.put("plate", plate);
        request.put("vehicleType", type);
        request.put("status", ParkingRequest.PENDING);
        request.put("reason", null);
        request.put("submittedAt", FieldValue.serverTimestamp());
        request.put("reviewedAt", null);
        request.put("reviewedBy", null);
        complete(firestore.collection("parkingRequests").document(apartmentId + "_" + plate)
                .set(request), callback);
    }

    public void review(ParkingRequest request, String uid, boolean approve, String reason,
                       DataCallback<Void> callback) {
        DocumentReference ref = firestore.collection("parkingRequests").document(request.id);
        DocumentReference vehicle = firestore.collection("approvedParkingPlates").document(request.plate);
        Task<Void> task = firestore.runTransaction(transaction -> {
            ParkingRequest current = transaction.get(ref).toObject(ParkingRequest.class);
            if (current == null || !ParkingRequest.PENDING.equals(current.status)
                    || current.submittedAt == null || !current.submittedAt.equals(request.submittedAt)) {
                throw new IllegalStateException(ALREADY_REVIEWED);
            }
            if (approve && transaction.get(vehicle).exists()) {
                throw new IllegalStateException(PLATE_IN_USE);
            }

            Map<String, Object> update = new HashMap<>();
            update.put("status", approve ? ParkingRequest.APPROVED : ParkingRequest.REJECTED);
            update.put("reason", reason);
            update.put("reviewedBy", uid);
            update.put("reviewedAt", FieldValue.serverTimestamp());
            if (approve) {
                Map<String, Object> registry = new HashMap<>();
                registry.put("requestId", request.id);
                transaction.set(vehicle, registry);
            }
            transaction.update(ref, update);
            return null;
        });
        complete(task, callback);
    }

    private void complete(Task<Void> task, DataCallback<Void> callback) {
        task.addOnSuccessListener(callback::onSuccess).addOnFailureListener(error -> {
            Throwable cause = error;
            while (cause != null) {
                if (PLATE_IN_USE.equals(cause.getMessage()) || ALREADY_REVIEWED.equals(cause.getMessage())) {
                    callback.onError(cause.getMessage());
                    return;
                }
                cause = cause.getCause();
            }
            callback.onError("");
        });
    }
}
