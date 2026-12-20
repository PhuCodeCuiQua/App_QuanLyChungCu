package com.example.quanlychungcu.feature.ticket.data;

import android.content.Context;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Limits;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.core.model.TicketCategory;
import com.example.quanlychungcu.core.model.TicketStatus;
import com.example.quanlychungcu.feature.ticket.model.TicketEvent;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TicketRepository {

    // PROJECT_RULES.md mục 3 và 6: danh sách tối đa 50; chuyển sang Limits khi A bổ sung.
    private static final int LIST_LIMIT = 50;

    private final FirebaseFirestore firestore;
    private final Context applicationContext;

    public TicketRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
        this.applicationContext = firestore.getApp().getApplicationContext();
    }

    public String newTicketId() {
        return firestore.collection(FirestoreCollections.TICKETS).document().getId();
    }

    public void create(String ticketId, Ticket ticket, DataCallback<String> callback) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_id));
            return;
        }
        if (ticket == null) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_ticket));
            return;
        }
        if (ticket.getImageUrls() == null || ticket.getImageUrls().size() > Limits.MAX_IMAGES) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_images));
            return;
        }
        if (!isValidCategory(ticket.getCategory())) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_category));
            return;
        }
        if (ticket.getApartmentId() == null || ticket.getApartmentId().trim().isEmpty()) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_apartment));
            return;
        }
        if (ticket.getCreatedBy() == null || ticket.getCreatedBy().trim().isEmpty()) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_creator));
            return;
        }

        ticket.setId(ticketId);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setResolution(null);
        ticket.setCreatedAt(null);
        ticket.setUpdatedAt(null);

        Map<String, Object> fields = new HashMap<>();
        fields.put("apartmentId", ticket.getApartmentId());
        fields.put("createdBy", ticket.getCreatedBy());
        fields.put("title", ticket.getTitle());
        fields.put("description", ticket.getDescription());
        fields.put("category", ticket.getCategory());
        fields.put("imageUrls", ticket.getImageUrls());
        fields.put("status", TicketStatus.OPEN);
        fields.put("resolution", null);
        fields.put("createdAt", FieldValue.serverTimestamp());
        fields.put("updatedAt", FieldValue.serverTimestamp());

        firestore.collection(FirestoreCollections.TICKETS)
                .document(ticketId)
                .set(fields)
                .addOnSuccessListener(unused -> callback.onSuccess(ticketId))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.ticket_error_create)));
    }

    public ListenerRegistration listenMyTickets(String uid, DataCallback<List<Ticket>> callback) {
        return firestore.collection(FirestoreCollections.TICKETS)
                .whereEqualTo("createdBy", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(LIST_LIMIT)
                .addSnapshotListener((snapshot, exception) -> {
                    if (exception != null || snapshot == null) {
                        callback.onError(applicationContext.getString(R.string.ticket_error_load));
                        return;
                    }
                    deliverTickets(snapshot.getDocuments(), callback);
                });
    }

    public void getTicketsByStatus(String status, DataCallback<List<Ticket>> callback) {
        firestore.collection(FirestoreCollections.TICKETS)
                .whereEqualTo("status", status)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(LIST_LIMIT)
                .get()
                .addOnSuccessListener(snapshot -> deliverTickets(snapshot.getDocuments(), callback))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.ticket_error_load)));
    }

    public void countTicketsByStatus(String status, DataCallback<Long> callback) {
        firestore.collection(FirestoreCollections.TICKETS)
                .whereEqualTo("status", status)
                .count()
                .get(com.google.firebase.firestore.AggregateSource.SERVER)
                .addOnSuccessListener(snapshot -> callback.onSuccess(snapshot.getCount()))
                .addOnFailureListener(exception ->
                        callback.onError(applicationContext.getString(R.string.ticket_error_load)));
    }

    public void getOverdueTickets(DataCallback<List<Ticket>> callback) {
        firestore.collection(FirestoreCollections.TICKETS)
                .whereIn("status", Arrays.asList(TicketStatus.OPEN, TicketStatus.IN_PROGRESS))
                .whereLessThan("dueAt", new Date())
                .orderBy("dueAt")
                .limit(LIST_LIMIT)
                .get()
                .addOnSuccessListener(result -> deliverTickets(result.getDocuments(), callback))
                .addOnFailureListener(error -> callback.onError(applicationContext.getString(R.string.ticket_error_load)));
    }

    public ListenerRegistration listenHistory(String ticketId, DataCallback<List<TicketEvent>> callback) {
        return firestore.collection(FirestoreCollections.TICKETS).document(ticketId)
                .collection("history").orderBy("createdAt", Query.Direction.DESCENDING).limit(LIST_LIMIT)
                .addSnapshotListener((result, error) -> {
                    if (error != null || result == null) {
                        callback.onError(applicationContext.getString(R.string.ticket_error_load));
                    } else {
                        callback.onSuccess(result.toObjects(TicketEvent.class));
                    }
                });
    }

    public void assign(String ticketId, String assignee, Date dueAt, DataCallback<Void> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("assignee", assignee);
        updates.put("dueAt", dueAt);
        saveWithHistory(ticketId, "ASSIGNMENT", updates, callback);
    }

    private void saveWithHistory(String ticketId, String kind, Map<String, Object> updates,
                                 DataCallback<Void> callback) {
        DocumentReference ticket = firestore.collection(FirestoreCollections.TICKETS).document(ticketId);
        DocumentReference history = ticket.collection("history").document();
        Map<String, Object> event = new HashMap<>(updates);
        event.put("kind", kind);
        event.put("createdAt", FieldValue.serverTimestamp());
        updates.put("lastEventId", history.getId());
        updates.put("updatedAt", FieldValue.serverTimestamp());
        firestore.batch().update(ticket, updates).set(history, event).commit()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(error ->
                        callback.onError(applicationContext.getString(R.string.ticket_error_update)));
    }

    public void updateStatus(String ticketId, String newStatus, String resolution,
                             DataCallback<Void> callback) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_id));
            return;
        }
        if (TicketStatus.RESOLVED.equals(newStatus)
                && (resolution == null || resolution.trim().isEmpty())) {
            callback.onError(applicationContext.getString(R.string.ticket_error_invalid_resolution));
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("resolution", resolution);
        saveWithHistory(ticketId, "STATUS", updates, callback);
    }

    private void deliverTickets(List<DocumentSnapshot> documents,
                                DataCallback<List<Ticket>> callback) {
        List<Ticket> tickets = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            Ticket ticket = document.toObject(Ticket.class);
            if (ticket == null) {
                callback.onError(applicationContext.getString(R.string.ticket_error_load));
                return;
            }
            ticket.setId(document.getId());
            tickets.add(ticket);
        }
        callback.onSuccess(tickets);
    }

    private boolean isValidCategory(String category) {
        return TicketCategory.ELECTRIC.equals(category)
                || TicketCategory.WATER.equals(category)
                || TicketCategory.ELEVATOR.equals(category)
                || TicketCategory.SECURITY.equals(category)
                || TicketCategory.CLEANING.equals(category)
                || TicketCategory.OTHER.equals(category);
    }
}
