package com.example.quanlychungcu.feature.amenities.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.amenities.data.AmenityRepository;
import com.example.quanlychungcu.feature.amenities.model.AmenityRequest;

import java.util.Date;
import java.util.List;

public final class AmenityViewModel extends ViewModel {
    final MutableLiveData<UiState<List<AmenityRequest>>> rows = new MutableLiveData<>();
    final MutableLiveData<UiState<AmenityRepository.Outcome>> operation = new MutableLiveData<>();
    private final AmenityRepository repository;
    private final String apartment;
    private final String uid;
    private boolean onlyPending;
    private int generation;

    AmenityViewModel(AmenityRepository repository, String apartment, String uid) {
        this.repository = repository;
        this.apartment = apartment;
        this.uid = uid;
        this.onlyPending = apartment == null;
    }

    void setOnlyPending(boolean value) {
        onlyPending = value;
        load();
    }

    boolean onlyPending() { return onlyPending; }

    void load() {
        int version = ++generation;
        rows.setValue(UiState.loading());
        repository.list(apartment, onlyPending).addOnCompleteListener(task -> {
            if (version != generation) return;
            if (!task.isSuccessful()) rows.setValue(UiState.error(null));
            else rows.setValue(task.getResult().isEmpty()
                    ? UiState.empty() : UiState.success(task.getResult()));
        });
    }

    void submit(String amenity, Date startAt) {
        if (isWorking()) return;
        operation.setValue(UiState.loading());
        repository.submit(apartment, uid, amenity, startAt)
                .addOnCompleteListener(task -> finish(task.isSuccessful() ? AmenityRepository.Outcome.SAVED : null));
    }

    void review(AmenityRequest request, boolean approve, String reason) {
        if (isWorking()) return;
        operation.setValue(UiState.loading());
        repository.review(request, uid, approve, reason).addOnCompleteListener(task ->
                finish(task.isSuccessful() ? task.getResult() : null));
    }

    boolean isWorking() {
        UiState<AmenityRepository.Outcome> value = operation.getValue();
        return value != null && value.getStatus() == UiState.Status.LOADING;
    }

    private void finish(AmenityRepository.Outcome outcome) {
        operation.setValue(outcome == null ? UiState.error(null) : UiState.success(outcome));
        load();
    }
}
