package com.example.quanlychungcu.feature.invoice.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.feature.invoice.data.PaymentReconciliationRepository;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.Blob;

import java.util.List;

public final class PaymentReconciliationViewModel extends ViewModel {
    final MutableLiveData<PaymentReconciliationRepository.Snapshot> invoice = new MutableLiveData<>();
    final MutableLiveData<List<PaymentReconciliationRepository.Event>> events = new MutableLiveData<>();
    final MutableLiveData<Boolean> loading = new MutableLiveData<>();
    final MutableLiveData<Boolean> error = new MutableLiveData<>();
    final MutableLiveData<Boolean> saved = new MutableLiveData<>();
    final MutableLiveData<Blob> attachment = new MutableLiveData<>();
    private final PaymentReconciliationRepository repository;
    private final String invoiceId;

    PaymentReconciliationViewModel(PaymentReconciliationRepository repository, String invoiceId) {
        this.repository = repository;
        this.invoiceId = invoiceId;
    }

    void load() {
        if (Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);
        error.setValue(false);
        var current = repository.load(invoiceId);
        var history = repository.history(invoiceId);
        Tasks.whenAll(current, history).addOnCompleteListener(result -> {
            loading.setValue(false);
            if (result.isSuccessful()) {
                invoice.setValue(current.getResult());
                events.setValue(history.getResult());
            } else {
                invoice.setValue(null);
                events.setValue(null);
                error.setValue(true);
            }
        });
    }

    void save(boolean reverse, String text) {
        var expected = invoice.getValue();
        if (expected == null || Boolean.TRUE.equals(loading.getValue())) return;
        loading.setValue(true);
        error.setValue(false);
        repository.record(invoiceId, expected, reverse, text, reverse ? null : attachment.getValue())
                .addOnCompleteListener(result -> {
                    loading.setValue(false);
                    if (result.isSuccessful()) {
                        attachment.setValue(null);
                        saved.setValue(true);
                        load();
                    } else {
                        invoice.setValue(null);
                        error.setValue(true);
                    }
                });
    }

    com.google.android.gms.tasks.Task<Blob> loadProof(String eventId) {
        return repository.proof(invoiceId, eventId);
    }
}
