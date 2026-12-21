package com.example.quanlychungcu.feature.announcement.data;

import android.content.Context;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.WriteBatch;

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

    // Legacy notices have no pinned field. Merge recent and pinned queries without excluding them.
    public void getHighlights(DataCallback<List<Announcement>> callback) {
        com.google.firebase.firestore.CollectionReference collection =
                firestore.collection(FirestoreCollections.ANNOUNCEMENTS);
        com.google.android.gms.tasks.Tasks.<com.google.firebase.firestore.QuerySnapshot>whenAllSuccess(
                collection.whereEqualTo("pinned", true).get(),
                collection.orderBy("createdAt", Query.Direction.DESCENDING).limit(5).get())
                .addOnSuccessListener(results -> {
                    Map<String, Announcement> unique = new HashMap<>();
                    for (com.google.firebase.firestore.QuerySnapshot result : results) {
                        for (DocumentSnapshot doc : result) unique.put(doc.getId(), doc.toObject(Announcement.class));
                    }
                    List<Announcement> rows = new ArrayList<>(unique.values());
                    rows.sort(java.util.Comparator.comparing((Announcement item) -> item.pinned).reversed()
                            .thenComparing(Announcement::getCreatedAt,
                                    java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
                    callback.onSuccess(rows.subList(0, Math.min(5, rows.size())));
                })
                .addOnFailureListener(error -> callback.onError(applicationContext.getString(R.string.announcement_error_load)));
    }

    public void getLatest(DataCallback<List<Announcement>> callback) {
        firestore.collection(FirestoreCollections.ANNOUNCEMENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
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
                    announcements.sort((x, y) -> Boolean.compare(y.pinned, x.pinned));
                    callback.onSuccess(announcements);
                })
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_load)));
    }

    public void create(String title, String body, List<String> imageUrls, String createdByUid, boolean pinned, boolean hasPdf, byte[] pdf,
                       DataCallback<String> callback) {
        if (!hasValidImageUrls(imageUrls)) {
            callback.onError(applicationContext.getString(R.string.announcement_error_invalid_images));
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("pinned", pinned);
        data.put("hasPdf", hasPdf);
        data.put("title", title);
        data.put("body", body);
        data.put("imageUrls", imageUrls);
        data.put("createdBy", createdByUid);
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        DocumentReference ref = firestore.collection(FirestoreCollections.ANNOUNCEMENTS).document();
        WriteBatch batch = firestore.batch().set(ref, data);
        if (pdf != null) attach(batch, ref, pdf);
        batch.commit().addOnSuccessListener(unused -> callback.onSuccess(ref.getId()))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_create)));
    }

    public void update(String id, String title, String body, List<String> imageUrls, boolean pinned, boolean hasPdf, byte[] pdf,
                       DataCallback<Void> callback) {
        if (!hasValidImageUrls(imageUrls)) {
            callback.onError(applicationContext.getString(R.string.announcement_error_invalid_images));
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("pinned", pinned);
        data.put("hasPdf", hasPdf);
        data.put("title", title);
        data.put("body", body);
        data.put("imageUrls", imageUrls);
        data.put("updatedAt", FieldValue.serverTimestamp());

        DocumentReference ref = firestore.collection(FirestoreCollections.ANNOUNCEMENTS).document(id);
        WriteBatch batch = firestore.batch().update(ref, data);
        if (pdf != null) attach(batch, ref, pdf);
        else if (!hasPdf) batch.delete(ref.collection("files").document("pdf"));
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_update)));
    }

    public void delete(String id, DataCallback<Void> callback) {
        DocumentReference ref = firestore.collection(FirestoreCollections.ANNOUNCEMENTS).document(id);
        firestore.batch().delete(ref.collection("files").document("pdf")).delete(ref).commit()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.announcement_error_delete)));
    }

    private void attach(WriteBatch batch, DocumentReference ref, byte[] pdf) {
        batch.set(ref.collection("files").document("pdf"),
                java.util.Collections.singletonMap("data", Blob.fromBytes(pdf)));
    }

    public com.google.android.gms.tasks.Task<DocumentSnapshot> getPdf(String id) {
        return firestore.collection(FirestoreCollections.ANNOUNCEMENTS).document(id)
                .collection("files").document("pdf").get();
    }

    public com.google.android.gms.tasks.Task<DocumentSnapshot> getDetail(String id) {
        return firestore.collection(FirestoreCollections.ANNOUNCEMENTS).document(id).get();
    }

    private boolean hasValidImageUrls(List<String> imageUrls) {
        return imageUrls != null && imageUrls.size() <= Limits.MAX_IMAGES;
    }
}
