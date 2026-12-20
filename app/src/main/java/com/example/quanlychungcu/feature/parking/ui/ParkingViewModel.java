package com.example.quanlychungcu.feature.parking.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.parking.data.ParkingRepository;
import com.example.quanlychungcu.feature.parking.model.ParkingRequest;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class ParkingViewModel extends ViewModel {
    private final ParkingRepository repository;
    private final String apartmentId;
    private final String uid;
    private final MutableLiveData<UiState<List<ParkingRequest>>> rows = new MutableLiveData<>();
    private final MutableLiveData<UiState<Void>> operation = new MutableLiveData<>();
    private String plateFilter;
    private int loadVersion;

    public ParkingViewModel(ParkingRepository repository, String apartmentId, String uid) {
        this.repository = repository;
        this.apartmentId = apartmentId;
        this.uid = uid;
    }

    public LiveData<UiState<List<ParkingRequest>>> rows() { return rows; }
    public LiveData<UiState<Void>> operation() { return operation; }

    public static String normalizePlate(String text) {
        return text.trim().toUpperCase(Locale.ROOT).replaceAll("[.\\s-]", "");
    }

    public static boolean validPlate(String plate) {
        return plate.matches("[A-Z0-9]{5,12}") && plate.matches(".*[0-9].*");
    }

    public void filter(String plate) {
        plateFilter = plate;
        load();
    }

    public void load() {
        int version = ++loadVersion;
        rows.setValue(UiState.loading());
        repository.list(apartmentId, plateFilter, new DataCallback<List<ParkingRequest>>() {
            @Override public void onSuccess(List<ParkingRequest> data) {
                if (version != loadVersion) return;
                data.sort(Comparator.comparing((ParkingRequest entry) -> entry.submittedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())));
                rows.setValue(data.isEmpty() ? UiState.empty() : UiState.success(data));
            }

            @Override public void onError(String message) {
                if (version == loadVersion) rows.setValue(UiState.error(message));
            }
        });
    }

    public void submit(String plate, String type) {
        if (isSaving()) return;
        operation.setValue(UiState.loading());
        repository.submit(apartmentId, uid, plate, type, mutation());
    }

    public void review(ParkingRequest entry, boolean approved, String reason) {
        if (isSaving()) return;
        operation.setValue(UiState.loading());
        repository.review(entry, uid, approved, reason, mutation());
    }

    public void requestEnd(ParkingRequest entry, String plate, String type) {
        if (isSaving()) return;
        operation.setValue(UiState.loading());
        repository.requestEnd(entry, uid, plate, type, mutation());
    }

    public void confirmEnd(ParkingRequest entry, Date endDate) {
        if (isSaving()) return;
        operation.setValue(UiState.loading());
        repository.confirmEnd(entry, uid, endDate, mutation());
    }

    public void consumeOperation() { operation.setValue(UiState.empty()); }

    public boolean isSaving() {
        UiState<Void> value = operation.getValue();
        return value != null && value.getStatus() == UiState.Status.LOADING;
    }

    private DataCallback<Void> mutation() {
        return new DataCallback<Void>() {
            @Override public void onSuccess(Void unused) {
                operation.setValue(UiState.success(null));
                load();
            }

            @Override public void onError(String message) {
                operation.setValue(UiState.error(message));
                load();
            }
        };
    }
}
