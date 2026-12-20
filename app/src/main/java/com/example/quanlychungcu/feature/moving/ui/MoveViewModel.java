package com.example.quanlychungcu.feature.moving.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.moving.data.MoveRepository;
import com.example.quanlychungcu.feature.moving.model.MoveRequest;

import java.util.Date;
import java.util.List;

public final class MoveViewModel extends ViewModel {
    final MutableLiveData<UiState<List<MoveRequest>>> rows = new MutableLiveData<>();
    final MutableLiveData<UiState<MoveRepository.Outcome>> operation = new MutableLiveData<>();
    private final MoveRepository repository;
    private final String apartment;
    private final String uid;
    private boolean onlyPending;
    private int generation;

    MoveViewModel(MoveRepository repository, String apartment, String uid) {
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

    void submit(Date startAt) {
        if (isWorking()) return;
        operation.setValue(UiState.loading());
        repository.submit(apartment, uid, startAt)
                .addOnCompleteListener(task -> finish(task.isSuccessful() ? MoveRepository.Outcome.SAVED : null));
    }

    void review(MoveRequest request, boolean approve, String reason) {
        if (isWorking()) return;
        operation.setValue(UiState.loading());
        repository.review(request, uid, approve, reason).addOnCompleteListener(task ->
                finish(task.isSuccessful() ? task.getResult() : null));
    }

    boolean isWorking() {
        UiState<MoveRepository.Outcome> value = operation.getValue();
        return value != null && value.getStatus() == UiState.Status.LOADING;
    }

    private void finish(MoveRepository.Outcome outcome) {
        operation.setValue(outcome == null ? UiState.error(null) : UiState.success(outcome));
        load();
    }
}
