package com.example.quanlychungcu.feature.hotline.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.feature.hotline.model.Hotline;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class HotlineRepository {
    private final CollectionReference contacts;

    public HotlineRepository(FirebaseFirestore db) {
        contacts = db.collection("hotlines");
    }

    public ListenerRegistration listen(DataCallback<Map<String, String>> callback) {
        return contacts.addSnapshotListener(MetadataChanges.INCLUDE, (snapshot, error) -> {
            if (error != null) {
                callback.onError(error.getMessage());
                return;
            }
            if (snapshot.getMetadata().hasPendingWrites()) return;
            Map<String, String> numbers = new HashMap<>();
            for (DocumentSnapshot doc : snapshot) {
                String phone = doc.getString("phone");
                if (Hotline.valid(phone)) numbers.put(doc.getId(), phone);
            }
            if (!snapshot.getMetadata().isFromCache() || !numbers.isEmpty()) callback.onSuccess(numbers);
        });
    }

    public void save(String key, String phone, DataCallback<Void> callback) {
        if (phone != null && !Hotline.valid(phone)) {
            callback.onError(key);
            return;
        }
        (phone == null ? contacts.document(key).delete()
                : contacts.document(key).set(Collections.singletonMap("phone", phone)))
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(error -> callback.onError(error.getMessage()));
    }
}
