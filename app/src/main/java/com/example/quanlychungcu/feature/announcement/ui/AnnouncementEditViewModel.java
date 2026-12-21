package com.example.quanlychungcu.feature.announcement.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.announcement.data.AnnouncementRepository;

import java.util.List;

public final class AnnouncementEditViewModel extends ViewModel {
    boolean pinned;
    boolean hasPdf;
    byte[] pdf;
    private final AnnouncementRepository repository;
    private final MutableLiveData<UiState<Boolean>> saveState = new MutableLiveData<>();

    public AnnouncementEditViewModel(AnnouncementRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState<Boolean>> getSaveState() {
        return saveState;
    }

    public void create(String title, String body, List<String> imageUrls, String createdBy) {
        if (isLoading()) {
            return;
        }
        saveState.setValue(UiState.loading());
        repository.create(title, body, imageUrls, createdBy, pinned, hasPdf, pdf, new DataCallback<String>() {
            @Override
            public void onSuccess(String ignored) {
                saveState.setValue(UiState.success(Boolean.TRUE));
            }

            @Override
            public void onError(String message) {
                saveState.setValue(UiState.error(message));
            }
        });
    }

    public void update(String id, String title, String body, List<String> imageUrls) {
        if (isLoading()) {
            return;
        }
        saveState.setValue(UiState.loading());
        repository.update(id, title, body, imageUrls, pinned, hasPdf, pdf, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void ignored) {
                saveState.setValue(UiState.success(Boolean.TRUE));
            }

            @Override
            public void onError(String message) {
                saveState.setValue(UiState.error(message));
            }
        });
    }

    public void consumeSaveState() {
        saveState.setValue(null);
    }

    private boolean isLoading() {
        UiState<Boolean> state = saveState.getValue();
        return state != null && state.getStatus() == UiState.Status.LOADING;
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final AnnouncementRepository repository;

        public Factory(AnnouncementRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(AnnouncementEditViewModel.class)) {
                return modelClass.cast(new AnnouncementEditViewModel(repository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
