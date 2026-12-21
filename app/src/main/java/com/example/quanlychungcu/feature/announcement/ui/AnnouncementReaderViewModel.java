package com.example.quanlychungcu.feature.announcement.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Announcement;
import com.example.quanlychungcu.feature.announcement.data.AnnouncementRepository;

import java.util.List;

class AnnouncementReaderViewModel extends ViewModel {
    private final AnnouncementRepository repository;
    private final MutableLiveData<UiState<List<Announcement>>> list = new MutableLiveData<>();
    private final MutableLiveData<UiState<Announcement>> detail = new MutableLiveData<>();

    AnnouncementReaderViewModel(AnnouncementRepository repository) {
        this.repository = repository;
    }

    LiveData<UiState<List<Announcement>>> getList() {
        return list;
    }

    LiveData<UiState<Announcement>> getDetail() {
        return detail;
    }

    void loadList() {
        if (isLoading(list.getValue())) {
            return;
        }
        list.setValue(UiState.loading());
        repository.getLatest(new DataCallback<List<Announcement>>() {
            @Override
            public void onSuccess(List<Announcement> items) {
                list.setValue(items.isEmpty() ? UiState.empty() : UiState.success(items));
            }

            @Override
            public void onError(String message) {
                list.setValue(UiState.error(message));
            }
        });
    }

    void loadDetail(String id) {
        if (isLoading(detail.getValue())) {
            return;
        }
        detail.setValue(UiState.loading());
        repository.getDetail(id).addOnSuccessListener(doc -> {
            Announcement item = doc.toObject(Announcement.class);
            detail.setValue(item == null ? UiState.empty() : UiState.success(item));
        }).addOnFailureListener(error -> detail.setValue(UiState.error("Không thể tải bản tin.")));
    }

    private boolean isLoading(UiState<?> state) {
        return state != null && state.getStatus() == UiState.Status.LOADING;
    }

    static class Factory implements ViewModelProvider.Factory {
        private final AnnouncementRepository repository;

        Factory(AnnouncementRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(AnnouncementReaderViewModel.class)) {
                return modelClass.cast(new AnnouncementReaderViewModel(repository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
