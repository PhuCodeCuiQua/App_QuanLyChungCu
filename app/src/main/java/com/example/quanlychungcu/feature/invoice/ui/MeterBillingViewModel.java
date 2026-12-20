package com.example.quanlychungcu.feature.invoice.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.invoice.data.MeterBillingRepository;

import java.util.Date;
import java.util.List;

public final class MeterBillingViewModel extends ViewModel {
    public static final class Settings {
        final String period;
        final long electricity, water, service, parking;
        final Date dueAt;

        Settings(String period, long electricity, long water, long service, long parking, Date dueAt) {
            this.period = period;
            this.electricity = electricity;
            this.water = water;
            this.service = service;
            this.parking = parking;
            this.dueAt = dueAt;
        }
    }

    static final class Report {
        int created;
        int duplicates;
        int failed;
    }

    final MutableLiveData<UiState<List<MeterBillingRepository.Row>>> rows = new MutableLiveData<>();
    final MutableLiveData<Report> report = new MutableLiveData<>();
    final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MeterBillingRepository repository;
    private Settings settings;

    MeterBillingViewModel(MeterBillingRepository repository) {
        this.repository = repository;
    }

    void preview(Settings input) {
        if (Boolean.TRUE.equals(busy.getValue())) return;
        settings = input;
        refresh();
    }

    private void refresh() {
        busy.setValue(true);
        rows.setValue(UiState.loading());
        repository.preview(settings.period, settings.electricity, settings.water, settings.service,
                        settings.parking, settings.dueAt)
                .addOnSuccessListener(result -> {
                    busy.setValue(false);
                    rows.setValue(UiState.success(result));
                }).addOnFailureListener(error -> fail());
    }

    void save(String apartment, MeterBillingRepository.Reading reading) {
        if (Boolean.TRUE.equals(busy.getValue()) || settings == null) return;
        busy.setValue(true);
        repository.saveReading(settings.period, apartment, reading)
                .addOnSuccessListener(ignored -> refresh())
                .addOnFailureListener(error -> fail());
    }

    void issue(List<MeterBillingRepository.Row> eligible) {
        if (Boolean.TRUE.equals(busy.getValue()) || eligible.isEmpty()) return;
        busy.setValue(true);
        issueNext(eligible, 0, new Report());
    }

    private void issueNext(List<MeterBillingRepository.Row> eligible, int index, Report result) {
        if (index == eligible.size()) {
            report.setValue(result);
            refresh();
            return;
        }
        repository.issue(eligible.get(index)).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == MeterBillingRepository.Result.FAILED) {
                result.failed++;
            } else if (task.getResult() == MeterBillingRepository.Result.DUPLICATE) {
                result.duplicates++;
            } else {
                result.created++;
            }
            issueNext(eligible, index + 1, result);
        });
    }

    private void fail() {
        busy.setValue(false);
        rows.setValue(UiState.error(null));
    }
}
