package com.example.quanlychungcu.feature.notifications.data;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class ResidentNotificationRepository {
    public static final String PREFERENCES = "resident_notifications";

    public static String readKey(String uid) {
        return "read_" + uid;
    }
    public enum Kind { INVOICE, TICKET, PARKING, PARKING_ENDED, MOVING, CARD, AMENITY }
    public interface Listener {
        void onItems(Kind kind, List<Entry> items);
        void onError(Kind kind);
    }

    public static final class Entry {
        public final Kind kind;
        public final String key;
        public final String id;
        public final String label;
        public final String status;
        public final String reason;
        public final Date time;

        Entry(Kind kind, String key, String id, String label, String status, String reason, Date time) {
            this.kind = kind;
            this.key = key;
            this.id = id;
            this.label = label;
            this.status = status;
            this.reason = reason;
            this.time = time;
        }
    }

    private final FirebaseFirestore firestore;

    public ResidentNotificationRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    public List<ListenerRegistration> listen(String uid, String apartment, Listener listener) {
        List<ListenerRegistration> registrations = new ArrayList<>();
        registrations.add(watch("tickets", "createdBy", uid, "updatedAt", Kind.TICKET, listener));
        registrations.add(watch("residentCardRequests", "createdBy", uid, "reviewedAt", Kind.CARD, listener));
        if (apartment != null && !apartment.isEmpty()) {
            registrations.add(watch("invoices", "apartmentId", apartment, "createdAt", Kind.INVOICE, listener));
            registrations.add(watch("parkingRequests", "apartmentId", apartment, "reviewedAt", Kind.PARKING, listener));
            registrations.add(watch("parkingHistory", "apartmentId", apartment, "endedAt", Kind.PARKING_ENDED, listener));
            registrations.add(watch("moveRequests", "apartmentId", apartment, "reviewedAt", Kind.MOVING, listener));
            registrations.add(watch("amenityRequests", "apartmentId", apartment, "reviewedAt", Kind.AMENITY, listener));
        }
        return registrations;
    }

    private ListenerRegistration watch(String collection, String owner, String value, String order,
                                      Kind kind, Listener listener) {
        return firestore.collection(collection).whereEqualTo(owner, value)
                .orderBy(order, Query.Direction.DESCENDING).limit(30)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        listener.onError(kind);
                        return;
                    }
                    List<Entry> entries = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Entry entry = entry(doc, kind, order);
                        if (entry != null) entries.add(entry);
                    }
                    listener.onItems(kind, entries);
                });
    }

    private Entry entry(DocumentSnapshot doc, Kind kind, String dateField) {
        Date time = doc.getDate(dateField);
        if (time == null) return null;
        String state = doc.getString("status");
        String label;
        switch (kind) {
            case INVOICE:
                label = doc.getString("period");
                state = "";
                break;
            case TICKET:
                if (!"IN_PROGRESS".equals(state) && !"RESOLVED".equals(state)) return null;
                label = doc.getString("title");
                break;
            case PARKING_ENDED:
                label = doc.getString("plate");
                break;
            default:
                if (!"APPROVED".equals(state) && !"REJECTED".equals(state)) return null;
                label = kind == Kind.PARKING ? doc.getString("plate")
                        : kind == Kind.MOVING ? doc.getString("direction")
                        : kind == Kind.CARD ? doc.getString("type")
                        : kind == Kind.AMENITY ? doc.getString("amenity") : null;
                break;
        }
        String key = kind.name() + "/" + doc.getId() + "/" + state;
        if (kind == Kind.PARKING) key += "/" + time.getTime();
        return new Entry(kind, key, doc.getId(), label, state, doc.getString("reason"), time);
    }
}
