package com.example.quanlychungcu.feature.apartment.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ResidentApprovalRepository {
    public static final int PAGE_SIZE = 50;
    public static final String ERR_LOAD = "ERR_LOAD";
    public static final String ERR_SAVE = "ERR_SAVE";
    public static final String ERR_CHANGED = "ERR_CHANGED";
    public static final String ERR_APARTMENT = "ERR_APARTMENT";

    private final FirebaseFirestore firestore;
    private final CollectionReference users;
    private final CollectionReference apartments;

    public ResidentApprovalRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
        users = firestore.collection(FirestoreCollections.USERS);
        apartments = firestore.collection(FirestoreCollections.APARTMENTS);
    }

    public void list(String status, String afterId, DataCallback<List<User>> callback) {
        Query query = users.whereEqualTo("role", Role.RESIDENT)
                .whereEqualTo("status", status).orderBy(FieldPath.documentId()).limit(PAGE_SIZE);
        if (afterId != null) {
            query = query.startAfter(afterId);
        }
        query.get(Source.SERVER).addOnSuccessListener(snapshot -> {
            List<User> residents;
            try {
                residents = snapshot.toObjects(User.class);
            } catch (RuntimeException exception) {
                callback.onError(ERR_LOAD);
                return;
            }
            callback.onSuccess(residents);
        }).addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void assign(User resident, String apartmentId, DataCallback<Void> callback) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("apartmentId", apartmentId);
        if (UserStatus.PENDING.equals(resident.getStatus())) {
            fields.put("status", UserStatus.ACTIVE);
        }
        update(resident, apartmentId, fields, callback);
    }

    public void lock(User resident, DataCallback<Void> callback) {
        update(resident, null, Collections.singletonMap("status", UserStatus.LOCKED), callback);
    }

    private void update(User resident, String apartmentId, Map<String, Object> fields,
                        DataCallback<Void> callback) {
        DocumentReference user = users.document(resident.getId());
        firestore.runTransaction(transaction -> {
            DocumentSnapshot current = transaction.get(user);
            if (!Role.RESIDENT.equals(current.getString("role"))
                    || !resident.getStatus().equals(current.getString("status"))
                    || !Objects.equals(resident.getApartmentId(), current.getString("apartmentId"))) {
                throw conflict(ERR_CHANGED);
            }
            if (apartmentId != null && !Boolean.TRUE.equals(
                    transaction.get(apartments.document(apartmentId)).getBoolean("active"))) {
                throw conflict(ERR_APARTMENT);
            }
            transaction.update(user, fields);
            return (Void) null;
        }).addOnSuccessListener(callback::onSuccess).addOnFailureListener(exception -> {
            String message = exception.getMessage();
            if (ERR_CHANGED.equals(message) || ERR_APARTMENT.equals(message)) {
                callback.onError(message);
            } else {
                callback.onError(ERR_SAVE);
            }
        });
    }

    private FirebaseFirestoreException conflict(String code) {
        return new FirebaseFirestoreException(code, FirebaseFirestoreException.Code.FAILED_PRECONDITION);
    }
}
