package com.example.quanlychungcu.feature.apartment.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApartmentRepository {
    public static final int PAGE_SIZE = 50;
    public static final String ERR_DUPLICATE = "ERR_DUPLICATE";
    public static final String ERR_NOT_FOUND = "ERR_NOT_FOUND";
    public static final String ERR_LOAD = "ERR_LOAD";
    public static final String ERR_SAVE = "ERR_SAVE";

    private final FirebaseFirestore firestore;
    private final CollectionReference apartments;

    public ApartmentRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
        apartments = firestore.collection(FirestoreCollections.APARTMENTS);
    }

    public void list(String afterId, DataCallback<List<Apartment>> callback) {
        loadPage(apartments, afterId, callback);
    }

    public void listActive(String afterId, DataCallback<List<Apartment>> callback) {
        loadPage(apartments.whereEqualTo("active", true), afterId, callback);
    }

    private void loadPage(Query apartmentsQuery, String afterId, DataCallback<List<Apartment>> callback) {
        Query query = apartmentsQuery.orderBy(FieldPath.documentId()).limit(PAGE_SIZE);
        if (afterId != null) {
            query = query.startAfter(afterId);
        }
        query.get(Source.SERVER).addOnSuccessListener(snapshot -> {
            List<Apartment> items;
            try {
                items = snapshot.toObjects(Apartment.class);
            } catch (RuntimeException exception) {
                callback.onError(ERR_LOAD);
                return;
            }
            callback.onSuccess(items);
        }).addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void get(String id, DataCallback<Apartment> callback) {
        apartments.document(id).get(Source.SERVER).addOnSuccessListener(snapshot -> {
            Apartment apartment;
            try {
                apartment = snapshot.toObject(Apartment.class);
            } catch (RuntimeException exception) {
                callback.onError(ERR_LOAD);
                return;
            }
            if (apartment == null) {
                callback.onError(ERR_NOT_FOUND);
            } else {
                callback.onSuccess(apartment);
            }
        }).addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void getForResident(String uid, DataCallback<Apartment> callback) {
        firestore.collection(FirestoreCollections.USERS).document(uid).get(Source.SERVER)
                .addOnSuccessListener(profile -> {
                    if (!Role.RESIDENT.equals(profile.get("role"))
                            || !UserStatus.ACTIVE.equals(profile.get("status"))) {
                        callback.onError(ERR_LOAD);
                        return;
                    }
                    Object assignment = profile.get("apartmentId");
                    if (assignment == null) {
                        callback.onSuccess(null);
                    } else if (assignment instanceof String && !((String) assignment).trim().isEmpty()
                            && !((String) assignment).contains("/")) {
                        get((String) assignment, callback);
                    } else {
                        callback.onError(ERR_LOAD);
                    }
                })
                .addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void create(Apartment apartment, DataCallback<String> callback) {
        DocumentReference document = apartments.document(apartment.getCode());
        firestore.runTransaction(transaction -> {
            if (transaction.get(document).exists()) {
                throw new FirebaseFirestoreException(ERR_DUPLICATE,
                        FirebaseFirestoreException.Code.ALREADY_EXISTS);
            }
            transaction.set(document, apartment);
            return document.getId();
        }).addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(exception -> reportSaveError(exception, callback));
    }

    public void update(String id, Apartment apartment, DataCallback<String> callback) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("floor", apartment.getFloor());
        fields.put("areaM2", apartment.getAreaM2());
        fields.put("maxResidents", apartment.getMaxResidents());
        fields.put("active", apartment.isActive());
        apartments.document(id).update(fields)
                .addOnSuccessListener(unused -> callback.onSuccess(id))
                .addOnFailureListener(exception -> reportSaveError(exception, callback));
    }

    private void reportSaveError(Exception exception, DataCallback<String> callback) {
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) exception).getCode();
            if (code == FirebaseFirestoreException.Code.ALREADY_EXISTS) {
                callback.onError(ERR_DUPLICATE);
                return;
            }
            if (code == FirebaseFirestoreException.Code.NOT_FOUND) {
                callback.onError(ERR_NOT_FOUND);
                return;
            }
        }
        callback.onError(ERR_SAVE);
    }
}
