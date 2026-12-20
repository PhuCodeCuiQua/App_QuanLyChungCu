package com.example.quanlychungcu.feature.invoice.data;

import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.util.InvoiceCalculator;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MeterBillingRepository {
    private static final int PAGE_SIZE = 50;
    private final FirebaseFirestore firestore;
    private final InvoiceRepository invoices;

    public MeterBillingRepository(FirebaseFirestore firestore, InvoiceRepository invoices) {
        this.firestore = firestore;
        this.invoices = invoices;
    }

    public static final class Reading {
        public final long electricityStart, electricityEnd, waterStart, waterEnd;

        public Reading(long electricityStart, long electricityEnd, long waterStart, long waterEnd) {
            this.electricityStart = electricityStart;
            this.electricityEnd = electricityEnd;
            this.waterStart = waterStart;
            this.waterEnd = waterEnd;
        }
    }

    public static final class Row {
        public final String apartment;
        public final Reading reading;
        public final boolean duplicate;
        public final Invoice invoice;
        private final DocumentSnapshot readingSnapshot;

        private Row(String apartment, Reading reading, boolean duplicate,
                    Invoice invoice, DocumentSnapshot readingSnapshot) {
            this.apartment = apartment;
            this.reading = reading;
            this.duplicate = duplicate;
            this.invoice = invoice;
            this.readingSnapshot = readingSnapshot;
        }
    }

    public enum Result { CREATED, DUPLICATE, FAILED }

    public Task<List<Row>> preview(String period, long electricRate, long waterRate,
                                   long service, long parking, Date dueAt) {
        Task<List<DocumentSnapshot>> apartments = pages(
                firestore.collection("apartments").whereEqualTo("active", true));
        Task<List<DocumentSnapshot>> readings = pages(
                firestore.collection("meterReadings").whereEqualTo("period", period));
        Task<List<DocumentSnapshot>> existing = pages(
                firestore.collection("invoices").whereEqualTo("period", period));
        return Tasks.whenAll(apartments, readings, existing).onSuccessTask(ignored -> {
            Map<String, DocumentSnapshot> byApartment = new HashMap<>();
            for (DocumentSnapshot meter : readings.getResult()) {
                byApartment.put(meter.getString("apartmentId"), meter);
            }
            java.util.Set<String> billed = new java.util.HashSet<>();
            for (DocumentSnapshot invoice : existing.getResult()) {
                billed.add(invoice.getString("apartmentId"));
            }
            List<Row> rows = new ArrayList<>();
            for (DocumentSnapshot unit : apartments.getResult()) {
                String apartment = unit.getId();
                DocumentSnapshot meter = byApartment.get(apartment);
                Reading reading = parse(meter);
                boolean duplicate = billed.contains(apartment);
                Invoice invoice = reading == null || duplicate ? null
                        : calculate(apartment, period, reading, electricRate, waterRate, service, parking, dueAt);
                rows.add(new Row(apartment, reading, duplicate, invoice, meter));
            }
            return Tasks.forResult(rows);
        });
    }

    public Task<Void> saveReading(String period, String apartment, Reading reading) {
        Map<String, Object> data = new HashMap<>();
        data.put("period", period);
        data.put("apartmentId", apartment);
        data.put("electricityStart", reading.electricityStart);
        data.put("electricityEnd", reading.electricityEnd);
        data.put("waterStart", reading.waterStart);
        data.put("waterEnd", reading.waterEnd);
        data.put("updatedAt", FieldValue.serverTimestamp());
        return meter(period, apartment).set(data);
    }

    public Task<Result> issue(Row row) {
        return invoices.createInvoiceForReading(row.invoice, row.readingSnapshot);
    }

    private DocumentReference meter(String period, String apartment) {
        return firestore.collection("meterReadings").document(apartment + "_" + period);
    }

    private Reading parse(DocumentSnapshot meter) {
        if (meter == null) return null;
        Long electricStart = meter.getLong("electricityStart");
        Long electricEnd = meter.getLong("electricityEnd");
        Long waterStart = meter.getLong("waterStart");
        Long waterEnd = meter.getLong("waterEnd");
        if (electricStart == null || electricEnd == null || waterStart == null || waterEnd == null
                || electricStart < 0 || waterStart < 0 || electricEnd < electricStart || waterEnd < waterStart
                || electricEnd > 1_000_000_000L || waterEnd > 1_000_000_000L) return null;
        return new Reading(electricStart, electricEnd, waterStart, waterEnd);
    }

    private Invoice calculate(String apartment, String period, Reading reading, long electricRate,
                              long waterRate, long service, long parking, Date dueAt) {
        long electric = (reading.electricityEnd - reading.electricityStart) * electricRate;
        long water = (reading.waterEnd - reading.waterStart) * waterRate;
        long total = InvoiceCalculator.calculateTotal(electric, water, service, parking);
        if (!InvoiceCalculator.isValidInvoiceAmounts(electric, water, service, parking, total)) return null;
        Invoice invoice = new Invoice();
        invoice.setApartmentId(apartment);
        invoice.setPeriod(period);
        invoice.setElectricityVnd(electric);
        invoice.setWaterVnd(water);
        invoice.setServiceVnd(service);
        invoice.setParkingVnd(parking);
        invoice.setTotalVnd(total);
        invoice.setDueAt(dueAt);
        return invoice;
    }

    private Task<List<DocumentSnapshot>> pages(Query query) {
        Query ordered = query.orderBy(FieldPath.documentId()).limit(PAGE_SIZE);
        return fetch(ordered, ordered, new ArrayList<>());
    }

    private Task<List<DocumentSnapshot>> fetch(Query first, Query page, List<DocumentSnapshot> all) {
        return page.get(Source.SERVER).onSuccessTask(result -> {
            List<DocumentSnapshot> docs = result.getDocuments();
            all.addAll(docs);
            return docs.size() == PAGE_SIZE ? fetch(first, first.startAfter(docs.get(docs.size() - 1)), all)
                    : Tasks.forResult(all);
        });
    }
}
