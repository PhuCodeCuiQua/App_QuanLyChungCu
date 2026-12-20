package com.example.quanlychungcu.feature.cards.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.cards.data.CardRequestRepository;
import com.example.quanlychungcu.feature.cards.model.CardRequest;

import java.util.List;

public final class CardRequestViewModel extends ViewModel {
    final MutableLiveData<UiState<List<CardRequest>>> rows = new MutableLiveData<>();
    final MutableLiveData<UiState<CardRequestRepository.Outcome>> operation = new MutableLiveData<>();
    private final CardRequestRepository repository;
    private final String apartment;
    private final String uid;
    private final String residentName;
    private boolean onlyPending;
    private int generation;

    CardRequestViewModel(CardRequestRepository repository, String apartment, String uid, String residentName) {
        this.repository = repository;
        this.apartment = apartment;
        this.uid = uid;
        this.residentName = residentName;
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
        repository.list(apartment == null ? null : uid, onlyPending).addOnCompleteListener(task -> {
            if (version != generation) return;
            if (!task.isSuccessful()) rows.setValue(UiState.error(null));
            else rows.setValue(task.getResult().isEmpty()
                    ? UiState.empty() : UiState.success(task.getResult()));
        });
    }

    void submit(String type, String replacementReason) {
        if (isWorking()) return;
        operation.setValue(UiState.loading());
        repository.submit(apartment, uid, residentName, type, replacementReason)
                .addOnCompleteListener(task -> finish(task.isSuccessful() ? CardRequestRepository.Outcome.SAVED : null));
    }

    void review(CardRequest request, boolean approve, String reason) {
        if (isWorking()) return;
        operation.setValue(UiState.loading());
        repository.review(request, uid, approve, reason).addOnCompleteListener(task ->
                finish(task.isSuccessful() ? task.getResult() : null));
    }

    boolean isWorking() {
        UiState<CardRequestRepository.Outcome> value = operation.getValue();
        return value != null && value.getStatus() == UiState.Status.LOADING;
    }

    private void finish(CardRequestRepository.Outcome outcome) {
        operation.setValue(outcome == null ? UiState.error(null) : UiState.success(outcome));
        load();
    }
}
