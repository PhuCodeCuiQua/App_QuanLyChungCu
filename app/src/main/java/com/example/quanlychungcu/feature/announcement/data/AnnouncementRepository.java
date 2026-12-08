package com.example.quanlychungcu.feature.announcement.data;

import android.content.Context;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.Announcement;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Limits;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AnnouncementRepository {

    private final FirebaseFirestore firestore;
    private final Context applicationContext;

    public AnnouncementRepository(FirebaseFirestore firestore, Context context) {
        this.firestore = firestore;
        this.applicationContext = context.getApplicationContext();
    }

    public void getLatest(DataCallback<List<Announcement>> callback) {
        firestore.collection(FirestoreCollections.ANNOUNCEMENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Announcement> announcements = new ArrayList<>();
                    for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                        Announcement announcement = document.toObject(Announcement.class);
                        if (announcement == null) {
                            callback.onError(applicationContext.getString(R.string.announcement_error_load));
                            return;
                        }
                        announcement.setId(document.getId());
                        announcements.add(announcement);
                    }
                    callback.onSuccess(announcements);
                })
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_load)));
    }

    public void create(String title, String body, List<String> imageUrls, String createdByUid,
                       DataCallback<String> callback) {
        if (!hasValidImageUrls(imageUrls)) {
            callback.onError(applicationContext.getString(R.string.announcement_error_invalid_images));
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("body", body);
        data.put("imageUrls", imageUrls);
        data.put("createdBy", createdByUid);
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        firestore.collection(FirestoreCollections.ANNOUNCEMENTS)
                .add(data)
                .addOnSuccessListener(documentReference -> callback.onSuccess(documentReference.getId()))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_create)));
    }

    public void update(String id, String title, String body, List<String> imageUrls,
                       DataCallback<Void> callback) {
        if (!hasValidImageUrls(imageUrls)) {
            callback.onError(applicationContext.getString(R.string.announcement_error_invalid_images));
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("body", body);
        data.put("imageUrls", imageUrls);
        data.put("updatedAt", FieldValue.serverTimestamp());

        firestore.collection(FirestoreCollections.ANNOUNCEMENTS)
                .document(id)
                .update(data)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_update)));
    }

    public void delete(String id, DataCallback<Void> callback) {
        firestore.collection(FirestoreCollections.ANNOUNCEMENTS)
                .document(id)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_delete)));
    }

    private boolean hasValidImageUrls(List<String> imageUrls) {
        return imageUrls != null && imageUrls.size() <= Limits.MAX_IMAGES;
    }
}
