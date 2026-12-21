package com.example.quanlychungcu.feature.chat.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.feature.chat.model.Chat;
import com.google.firebase.firestore.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ChatRepository {
    private final FirebaseFirestore db;
    private final CollectionReference rooms;

    public ChatRepository(FirebaseFirestore db) {
        this.db = db;
        rooms = db.collection("chats");
    }

    public ListenerRegistration inbox(boolean admin, String uid, DataCallback<List<Chat>> cb) {
        if (admin) {
            return rooms.orderBy("updatedAt", Query.Direction.DESCENDING).addSnapshotListener(MetadataChanges.INCLUDE, (data, error) -> {
                if (error != null) cb.onError(error.getMessage());
                else if (!data.getMetadata().isFromCache() && !data.getMetadata().hasPendingWrites())
                    cb.onSuccess(data.toObjects(Chat.class));
            });
        }
        return rooms.document(uid).addSnapshotListener(MetadataChanges.INCLUDE, (data, error) -> {
            if (error != null) cb.onError(error.getMessage());
            else if (!data.getMetadata().isFromCache() && !data.getMetadata().hasPendingWrites())
                cb.onSuccess(data.exists() ? Collections.singletonList(data.toObject(Chat.class)) : Collections.emptyList());
        });
    }

    public ListenerRegistration history(String resident, int limit, DataCallback<List<Chat.Message>> cb) {
        return rooms.document(resident).collection("messages").orderBy("sentAt").limitToLast(limit)
                .addSnapshotListener(MetadataChanges.INCLUDE, (data, error) -> {
                    if (error != null) cb.onError(error.getMessage());
                    else if (!data.getMetadata().isFromCache() && !data.getMetadata().hasPendingWrites())
                        cb.onSuccess(data.toObjects(Chat.Message.class));
                });
    }

    public void send(Chat room, String uid, boolean admin, String text, byte[] photo, DataCallback<Void> cb) {
        // Room metadata must still match the profile if its apartment or name changed.
        db.collection("users").document(room.id).get(Source.SERVER)
                .addOnSuccessListener(profile -> write(room.id, profile, uid, admin, text, photo, cb))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    private void write(String resident, DocumentSnapshot profile, String uid, boolean admin,
                       String text, byte[] photo, DataCallback<Void> cb) {
        DocumentReference ref = rooms.document(resident);
        DocumentReference message = ref.collection("messages").document();
        Map<String, Object> info = new HashMap<>();
        info.put("name", profile.getString("displayName"));
        info.put("apartment", profile.getString("apartmentId"));
        info.put("fromAdmin", admin);
        info.put("lastId", message.getId());
        info.put("updatedAt", FieldValue.serverTimestamp());
        Map<String, Object> content = new HashMap<>();
        content.put("sender", uid);
        content.put("text", text);
        content.put("sentAt", FieldValue.serverTimestamp());
        content.put("photo", photo != null);
        WriteBatch batch = db.batch().set(ref, info).set(message, content);
        if (photo != null) batch.set(ref.collection("photos").document(message.getId()),
                Collections.singletonMap("data", Blob.fromBytes(photo)));
        batch.commit().addOnSuccessListener(cb::onSuccess).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void photo(String resident, String id, DataCallback<byte[]> cb) {
        rooms.document(resident).collection("photos").document(id).get(Source.SERVER)
                .addOnSuccessListener(data -> {
                    Blob blob = data.getBlob("data");
                    if (blob != null) cb.onSuccess(blob.toBytes());
                    else cb.onError(id);
                }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }
}
