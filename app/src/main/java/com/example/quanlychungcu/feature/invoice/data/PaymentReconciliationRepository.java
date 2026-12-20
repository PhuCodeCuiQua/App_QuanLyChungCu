package com.example.quanlychungcu.feature.invoice.data;

import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PaymentReconciliationRepository {
    public static final int MAX_PROOF_BYTES = 250_000;
    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;

    public static final class Snapshot {
        public final Invoice invoice;
        private final Object version;

        Snapshot(Invoice invoice, Object version) {
            this.invoice = invoice;
            this.version = version;
        }
    }

    public static final class Event {
        @com.google.firebase.firestore.DocumentId public String id;
        public String kind;
        public String actor;
        public Date createdAt;
        public String reference;
        public String reason;
        public boolean hasProof;
        public String previousEventId;
        public Date previousPaidAt;
        public String previousPaidBy;
    }

    public PaymentReconciliationRepository(FirebaseFirestore firestore, FirebaseAuth auth) {
        this.firestore = firestore;
        this.auth = auth;
    }

    public Task<Snapshot> load(String id) {
        return invoice(id).get(Source.SERVER).continueWith(task -> {
            DocumentSnapshot doc = task.getResult();
            Invoice data = doc.toObject(Invoice.class);
            if (data == null) throw new IllegalStateException("Invoice missing");
            return new Snapshot(data, versionOf(doc));
        });
    }

    public Task<List<Event>> history(String id) {
        return invoice(id).collection("paymentEvents").orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30).get(Source.SERVER).continueWith(task -> task.getResult().toObjects(Event.class));
    }

    public Task<Blob> proof(String id, String eventId) {
        return invoice(id).collection("paymentProofs").document(eventId).get(Source.SERVER)
                .continueWith(task -> task.getResult().getBlob("image"));
    }

    public Task<Void> record(String id, Snapshot expected, boolean reverse, String text, Blob proof) {
        DocumentReference invoice = invoice(id);
        DocumentReference event = invoice.collection("paymentEvents").document();
        FirebaseUser admin = auth.getCurrentUser();
        return firestore.runTransaction(transaction -> {
            if (admin == null) throw new IllegalStateException("No admin session");
            DocumentSnapshot current = transaction.get(invoice);
            String required = reverse ? InvoiceStatus.PAID : InvoiceStatus.UNPAID;
            if (!current.exists() || !required.equals(current.getString("status"))
                    || !Objects.equals(expected.version, versionOf(current))) {
                throw new IllegalStateException("Invoice changed");
            }

            Map<String, Object> data = new HashMap<>();
            data.put("kind", reverse ? "REVERSED" : "CONFIRMED");
            data.put("actor", admin.getUid());
            data.put("createdAt", FieldValue.serverTimestamp());
            data.put("reference", reverse ? null : text);
            data.put("reason", reverse ? text : null);
            data.put("hasProof", proof != null);
            data.put("previousEventId", current.getString("lastPaymentEventId"));
            data.put("previousPaidAt", current.get("paidAt"));
            data.put("previousPaidBy", current.get("paidBy"));

            Map<String, Object> updates = new HashMap<>();
            updates.put("status", reverse ? InvoiceStatus.UNPAID : InvoiceStatus.PAID);
            updates.put("paidAt", reverse ? null : FieldValue.serverTimestamp());
            updates.put("paidBy", reverse ? null : admin.getUid());
            updates.put("updatedAt", FieldValue.serverTimestamp());
            updates.put("lastPaymentEventId", event.getId());
            transaction.update(invoice, updates);
            transaction.set(event, data);
            if (proof != null) {
                Map<String, Object> evidence = new HashMap<>();
                evidence.put("image", proof);
                transaction.set(invoice.collection("paymentProofs").document(event.getId()), evidence);
            }
            return null;
        });
    }

    private Object versionOf(DocumentSnapshot document) {
        Object version = document.get("lastPaymentEventId");
        return version == null ? document.get("updatedAt") : version;
    }

    private DocumentReference invoice(String id) {
        return firestore.collection(FirestoreCollections.INVOICES).document(id);
    }
}
