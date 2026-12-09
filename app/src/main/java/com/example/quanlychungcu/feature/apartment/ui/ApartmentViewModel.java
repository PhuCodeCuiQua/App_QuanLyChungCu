package com.example.quanlychungcu.feature.apartment.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;

import java.util.ArrayList;
import java.util.List;

public class ApartmentViewModel extends ViewModel {
    private final ApartmentRepository repository;
    private final MutableLiveData<UiState<List<Apartment>>> listState = new MutableLiveData<>();
    private final MutableLiveData<UiState<Apartment>> detailState = new MutableLiveData<>();
    private final MutableLiveData<UiState<String>> saveState = new MutableLiveData<>();
    private final List<String> cursors = new ArrayList<>();

    public ApartmentViewModel(ApartmentRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState<List<Apartment>>> getListState() {
        return listState;
    }

    public LiveData<UiState<Apartment>> getDetailState() {
        return detailState;
    }

    public LiveData<UiState<String>> getSaveState() {
        return saveState;
    }

    public boolean hasPreviousPage() {
        return !cursors.isEmpty();
    }

    public void nextPage() {
        UiState<List<Apartment>> current = listState.getValue();
        if (current == null || current.getStatus() != UiState.Status.SUCCESS) {
            return;
        }
        List<Apartment> items = current.getData();
        if (items.size() == ApartmentRepository.PAGE_SIZE) {
            cursors.add(items.get(items.size() - 1).getId());
            loadList();
        }
    }

    public void previousPage() {
        if (hasPreviousPage() && !isLoading(listState)) {
            cursors.remove(cursors.size() - 1);
            loadList();
        }
    }

    public void loadList() {
        if (isLoading(listState)) {
            return;
        }
        listState.setValue(UiState.loading());
        String cursor = hasPreviousPage() ? cursors.get(cursors.size() - 1) : null;
        repository.list(cursor, new DataCallback<List<Apartment>>() {
            @Override
            public void onSuccess(List<Apartment> items) {
                listState.setValue(items.isEmpty() ? UiState.empty() : UiState.success(items));
            }

            @Override
            public void onError(String message) {
                listState.setValue(UiState.error(message));
            }
        });
    }

    public void loadDetail(String id) {
        if (isLoading(detailState)) {
            return;
        }
        detailState.setValue(UiState.loading());
        repository.get(id, callbackFor(detailState));
    }

    public void loadMyApartment(String uid) {
        if (isLoading(detailState)) {
            return;
        }
        detailState.setValue(UiState.loading());
        repository.getForResident(uid, new DataCallback<Apartment>() {
            @Override
            public void onSuccess(Apartment apartment) {
                detailState.setValue(apartment == null ? UiState.empty() : UiState.success(apartment));
            }

            @Override
            public void onError(String message) {
                detailState.setValue(UiState.error(message));
            }
        });
    }

    public void save(String id, Apartment apartment) {
        if (isLoading(saveState)) {
            return;
        }
        saveState.setValue(UiState.loading());
        DataCallback<String> callback = callbackFor(saveState);
        if (id == null) {
            repository.create(apartment, callback);
        } else {
            repository.update(id, apartment, callback);
        }
    }

    public void consumeSaveState() {
        saveState.setValue(null);
    }

    private boolean isLoading(LiveData<? extends UiState<?>> state) {
        UiState<?> value = state.getValue();
        return value != null && value.getStatus() == UiState.Status.LOADING;
    }

    private <T> DataCallback<T> callbackFor(MutableLiveData<UiState<T>> state) {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(T data) {
                state.setValue(UiState.success(data));
            }

            @Override
            public void onError(String message) {
                state.setValue(UiState.error(message));
            }
        };
    }

    public static class Factory implements ViewModelProvider.Factory {
        private final ApartmentRepository repository;

        public Factory(ApartmentRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(ApartmentViewModel.class)) {
                return modelClass.cast(new ApartmentViewModel(repository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
