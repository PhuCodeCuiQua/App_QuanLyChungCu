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

public final class AnnouncementAdminViewModel extends ViewModel {
    private final AnnouncementRepository repository;
    private final MutableLiveData<UiState<List<Announcement>>> announcements = new MutableLiveData<>();
    private final MutableLiveData<UiState<Boolean>> deleteState = new MutableLiveData<>();

    public AnnouncementAdminViewModel(AnnouncementRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState<List<Announcement>>> getAnnouncements() {
        return announcements;
    }

    public LiveData<UiState<Boolean>> getDeleteState() {
        return deleteState;
    }

    public void loadAnnouncements() {
        announcements.setValue(UiState.loading());
        repository.getLatest(new DataCallback<List<Announcement>>() {
            @Override
            public void onSuccess(List<Announcement> items) {
                announcements.setValue(items.isEmpty()
                        ? UiState.empty()
                        : UiState.success(items));
            }

            @Override
            public void onError(String message) {
                announcements.setValue(UiState.error(message));
            }
        });
    }

    public void deleteAnnouncement(String id) {
        if (isLoading(deleteState.getValue())) {
            return;
        }
        deleteState.setValue(UiState.loading());
        repository.delete(id, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void ignored) {
                deleteState.setValue(UiState.success(Boolean.TRUE));
            }

            @Override
            public void onError(String message) {
                deleteState.setValue(UiState.error(message));
            }
        });
    }

    public void consumeDeleteState() {
        deleteState.setValue(null);
    }

    private boolean isLoading(UiState<?> state) {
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
            if (modelClass.isAssignableFrom(AnnouncementAdminViewModel.class)) {
                return modelClass.cast(new AnnouncementAdminViewModel(repository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
