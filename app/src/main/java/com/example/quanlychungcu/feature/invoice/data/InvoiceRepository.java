package com.example.quanlychungcu.feature.invoice.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import com.example.quanlychungcu.core.model.Limits;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class InvoiceRepository {

    public static final String ERR_DUPLICATE_PERIOD = "ERR_DUPLICATE_PERIOD";
    public static final String ERR_ALREADY_PAID = "ERR_ALREADY_PAID";
    public static final String ERR_NOT_FOUND = "ERR_NOT_FOUND";
    public static final String ERR_INVALID_STATUS = "ERR_INVALID_STATUS";
    public static final String ERR_INVALID_INVOICE = "ERR_INVALID_INVOICE";
    public static final String ERR_NOT_SIGNED_IN = "ERR_NOT_SIGNED_IN";
    public static final String ERR_CREATE = "ERR_CREATE";
    public static final String ERR_UPDATE = "ERR_UPDATE";
    public static final String ERR_LOAD = "ERR_LOAD";

    public static final int RESIDENT_INVOICE_PAGE_SIZE = 20;
    public static final int ADMIN_INVOICE_PAGE_SIZE = 50;
    private static final Pattern PERIOD_PATTERN = Pattern.compile("[0-9]{4}-(0[1-9]|1[0-2])");

    private final FirebaseFirestore firestore;
    private final FirebaseAuth auth;

    public InvoiceRepository(FirebaseFirestore firestore, FirebaseAuth auth) {
        this.firestore = firestore;
        this.auth = auth;
    }

    public void createInvoice(Invoice invoice, DataCallback<String> callback) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            callback.onError(ERR_NOT_SIGNED_IN);
            return;
        }
        if (!isValidInvoice(invoice)) {
            callback.onError(ERR_INVALID_INVOICE);
            return;
        }

        String invoiceId = invoice.getApartmentId() + "_" + invoice.getPeriod();
        invoice.setId(invoiceId);
        invoice.setStatus(InvoiceStatus.UNPAID);
        invoice.setPaidAt(null);
        invoice.setPaidBy(null);
        invoice.setCreatedBy(currentUser.getUid());
        invoice.setCreatedAt(null);
        invoice.setUpdatedAt(null);

        DocumentReference invoiceRef = firestore.collection(FirestoreCollections.INVOICES)
                .document(invoiceId);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot existing = transaction.get(invoiceRef);
            if (existing.exists()) {
                return false;
            }
            transaction.set(invoiceRef, invoice);
            return true;
        }).addOnSuccessListener(created -> {
            if (created) {
                callback.onSuccess(invoiceId);
            } else {
                callback.onError(ERR_DUPLICATE_PERIOD);
            }
        }).addOnFailureListener(exception -> callback.onError(ERR_CREATE));
    }

    Task<MeterBillingRepository.Result> createInvoiceForReading(Invoice invoice, DocumentSnapshot reading) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || !isValidInvoice(invoice) || reading == null) {
            return Tasks.forResult(MeterBillingRepository.Result.FAILED);
        }

        String id = invoice.getApartmentId() + "_" + invoice.getPeriod();
        invoice.setId(id);
        invoice.setStatus(InvoiceStatus.UNPAID);
        invoice.setCreatedBy(user.getUid());
        DocumentReference target = firestore.collection(FirestoreCollections.INVOICES).document(id);
        DocumentReference apartment = firestore.collection(FirestoreCollections.APARTMENTS)
                .document(invoice.getApartmentId());
        return firestore.runTransaction(transaction -> {
            if (transaction.get(target).exists()) return MeterBillingRepository.Result.DUPLICATE;
            if (!Boolean.TRUE.equals(transaction.get(apartment).getBoolean("active"))) {
                return MeterBillingRepository.Result.FAILED;
            }
            DocumentSnapshot current = transaction.get(reading.getReference());
            if (!current.exists() || !java.util.Objects.equals(reading.getData(), current.getData())) {
                return MeterBillingRepository.Result.FAILED;
            }
            transaction.set(target, invoice);
            return MeterBillingRepository.Result.CREATED;
        });
    }

    public void markPaid(String invoiceId, DataCallback<Void> callback) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            callback.onError(ERR_NOT_SIGNED_IN);
            return;
        }

        DocumentReference invoiceRef = firestore.collection(FirestoreCollections.INVOICES)
                .document(invoiceId);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot snapshot = transaction.get(invoiceRef);
            if (!snapshot.exists()) {
                return ERR_NOT_FOUND;
            }

            String status = snapshot.getString("status");
            if (InvoiceStatus.PAID.equals(status)) {
                return ERR_ALREADY_PAID;
            }
            if (!InvoiceStatus.UNPAID.equals(status)) {
                return ERR_INVALID_STATUS;
            }

            Map<String, Object> updates = new HashMap<>();
            updates.put("status", InvoiceStatus.PAID);
            updates.put("paidAt", FieldValue.serverTimestamp());
            updates.put("paidBy", currentUser.getUid());
            updates.put("updatedAt", FieldValue.serverTimestamp());
            transaction.update(invoiceRef, updates);
            return "";
        }).addOnSuccessListener(result -> {
            if (result.isEmpty()) {
                callback.onSuccess(null);
            } else {
                callback.onError(result);
            }
        }).addOnFailureListener(exception -> callback.onError(ERR_UPDATE));
    }

    public void getResidentInvoices(String apartmentId, DataCallback<List<Invoice>> callback) {
        getResidentInvoices(apartmentId, null, callback);
    }

    public void getResidentInvoices(String apartmentId, String afterPeriod,
                                    DataCallback<List<Invoice>> callback) {
        Query query = firestore.collection(FirestoreCollections.INVOICES)
                .whereEqualTo("apartmentId", apartmentId)
                .orderBy("period", Query.Direction.DESCENDING)
                .limit(RESIDENT_INVOICE_PAGE_SIZE);
        if (afterPeriod != null) {
            query = query.startAfter(afterPeriod);
        }
        query
                .get()
                .addOnSuccessListener(snapshot -> deliverInvoices(snapshot.getDocuments(), callback))
                .addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void getInvoicesForPeriod(String period, DataCallback<List<Invoice>> callback) {
        getInvoicesForPeriod(period, null, callback);
    }

    public void getInvoicesForPeriod(String period, String afterApartmentId,
                                     DataCallback<List<Invoice>> callback) {
        Query query = firestore.collection(FirestoreCollections.INVOICES)
                .whereEqualTo("period", period)
                .orderBy("apartmentId", Query.Direction.ASCENDING)
                .limit(ADMIN_INVOICE_PAGE_SIZE);
        if (afterApartmentId != null) {
            query = query.startAfter(afterApartmentId);
        }
        query
                .get()
                .addOnSuccessListener(snapshot -> deliverInvoices(snapshot.getDocuments(), callback))
                .addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void getAllInvoicesForPeriod(String period, DataCallback<List<Invoice>> callback) {
        Query query = firestore.collection(FirestoreCollections.INVOICES)
                .whereEqualTo("period", period)
                .orderBy("apartmentId", Query.Direction.ASCENDING)
                .limit(ADMIN_INVOICE_PAGE_SIZE);
        loadInvoicePages(query, query, new ArrayList<>(), callback);
    }

    private void loadInvoicePages(Query baseQuery, Query pageQuery, List<DocumentSnapshot> documents,
                                  DataCallback<List<Invoice>> callback) {
        pageQuery.get(com.google.firebase.firestore.Source.SERVER)
                .addOnSuccessListener(page -> {
                    List<DocumentSnapshot> pageDocuments = page.getDocuments();
                    documents.addAll(pageDocuments);
                    if (pageDocuments.size() < ADMIN_INVOICE_PAGE_SIZE) {
                        deliverInvoices(documents, callback);
                    } else {
                        DocumentSnapshot last = pageDocuments.get(pageDocuments.size() - 1);
                        loadInvoicePages(baseQuery, baseQuery.startAfter(last), documents, callback);
                    }
                })
                .addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    private void deliverInvoices(List<DocumentSnapshot> documents,
                                 DataCallback<List<Invoice>> callback) {
        List<Invoice> invoices = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            Invoice invoice = document.toObject(Invoice.class);
            if (invoice == null) {
                callback.onError(ERR_LOAD);
                return;
            }
            invoice.setId(document.getId());
            invoices.add(invoice);
        }
        callback.onSuccess(invoices);
    }

    private boolean isValidInvoice(Invoice invoice) {
        if (invoice == null
                || invoice.getApartmentId() == null
                || invoice.getApartmentId().trim().isEmpty()
                || invoice.getPeriod() == null
                || !PERIOD_PATTERN.matcher(invoice.getPeriod()).matches()
                || invoice.getDueAt() == null) {
            return false;
        }

        long electricity = invoice.getElectricityVnd();
        long water = invoice.getWaterVnd();
        long service = invoice.getServiceVnd();
        long parking = invoice.getParkingVnd();
        return isValidAmount(electricity)
                && isValidAmount(water)
                && isValidAmount(service)
                && isValidAmount(parking)
                && invoice.getTotalVnd() > 0
                && invoice.getTotalVnd() == electricity + water + service + parking;
    }

    private boolean isValidAmount(long amount) {
        return amount >= 0 && amount <= Limits.MAX_FEE_VND;
    }
}
