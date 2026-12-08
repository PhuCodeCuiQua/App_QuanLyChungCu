package com.example.quanlychungcu.feature.apartment.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;
import com.example.quanlychungcu.feature.apartment.data.ResidentApprovalRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

class ResidentApprovalViewModel extends ViewModel {
    private final ResidentApprovalRepository repository;
    private final MutableLiveData<User> selection = new MutableLiveData<>();
    private final MutableLiveData<UiState<Integer>> operation = new MutableLiveData<>();
    private String filter = UserStatus.PENDING;

    final Page<User> residents;
    final Page<Apartment> apartments;

    ResidentApprovalViewModel(ResidentApprovalRepository repository, ApartmentRepository apartmentRepository) {
        this.repository = repository;
        residents = new Page<>((cursor, callback) -> repository.list(filter, cursor, callback),
                User::getId, ResidentApprovalRepository.PAGE_SIZE);
        apartments = new Page<>(apartmentRepository::listActive, Apartment::getId,
                ApartmentRepository.PAGE_SIZE);
    }

    LiveData<User> getSelection() {
        return selection;
    }

    LiveData<UiState<Integer>> getOperation() {
        return operation;
    }

    String getFilter() {
        return filter;
    }

    void setFilter(String status) {
        if (!status.equals(filter)) {
            filter = status;
            residents.reset();
        }
    }

    void pickApartment(User resident) {
        selection.setValue(resident);
        apartments.reset();
    }

    void closePicker() {
        selection.setValue(null);
    }

    void assign(Apartment apartment, int successMessage) {
        User resident = selection.getValue();
        if (resident == null || isSaving()) {
            return;
        }
        operation.setValue(UiState.loading());
        repository.assign(resident, apartment.getId(), callback(successMessage));
    }

    void lock(User resident, int successMessage) {
        if (!isSaving()) {
            operation.setValue(UiState.loading());
            repository.lock(resident, callback(successMessage));
        }
    }

    boolean isSaving() {
        return operation.getValue() != null && operation.getValue().getStatus() == UiState.Status.LOADING;
    }

    void consumeOperation() {
        operation.setValue(null);
    }

    private DataCallback<Void> callback(int successMessage) {
        return new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                closePicker();
                residents.load();
                operation.setValue(UiState.success(successMessage));
            }

            @Override
            public void onError(String error) {
                if (ResidentApprovalRepository.ERR_CHANGED.equals(error)) {
                    closePicker();
                    residents.load();
                } else if (ResidentApprovalRepository.ERR_APARTMENT.equals(error)) {
                    apartments.load();
                }
                operation.setValue(UiState.error(error));
            }
        };
    }

    static final class Page<T> {
        interface Loader<T> {
            void load(String cursor, DataCallback<List<T>> callback);
        }

        final MutableLiveData<UiState<List<T>>> state = new MutableLiveData<>();
        private final Loader<T> loader;
        private final Function<T, String> id;
        private final int limit;
        private final List<String> cursors = new ArrayList<>();
        private int request;

        Page(Loader<T> loader, Function<T, String> id, int limit) {
            this.loader = loader;
            this.id = id;
            this.limit = limit;
        }

        boolean hasPrevious() {
            return !cursors.isEmpty();
        }

        boolean hasNext() {
            UiState<List<T>> value = state.getValue();
            return value != null && value.getStatus() == UiState.Status.SUCCESS
                    && value.getData().size() == limit;
        }

        void previous() {
            if (hasPrevious()) {
                cursors.remove(cursors.size() - 1);
                load();
            }
        }

        void next() {
            if (hasNext()) {
                List<T> items = state.getValue().getData();
                cursors.add(id.apply(items.get(items.size() - 1)));
                load();
            }
        }

        void reset() {
            cursors.clear();
            load();
        }

        void load() {
            int current = ++request;
            state.setValue(UiState.loading());
            loader.load(hasPrevious() ? cursors.get(cursors.size() - 1) : null,
                    new DataCallback<List<T>>() {
                        @Override
                        public void onSuccess(List<T> items) {
                            if (request == current) {
                                state.setValue(items.isEmpty() ? UiState.empty() : UiState.success(items));
                            }
                        }

                        @Override
                        public void onError(String message) {
                            if (request == current) {
                                state.setValue(UiState.error(message));
                            }
                        }
                    });
        }
    }

    static class Factory implements ViewModelProvider.Factory {
        private final ResidentApprovalRepository repository;
        private final ApartmentRepository apartmentRepository;

        Factory(ResidentApprovalRepository repository, ApartmentRepository apartmentRepository) {
            this.repository = repository;
            this.apartmentRepository = apartmentRepository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(ResidentApprovalViewModel.class)) {
                return modelClass.cast(new ResidentApprovalViewModel(repository, apartmentRepository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
