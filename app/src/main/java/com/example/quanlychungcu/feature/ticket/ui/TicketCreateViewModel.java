package com.example.quanlychungcu.feature.ticket.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.feature.ticket.data.TicketRepository;

import java.util.ArrayList;
import java.util.List;

public final class TicketCreateViewModel extends ViewModel {
    private final TicketRepository repository;
    private final String uid;
    private final String apartmentId;
    private final String ticketId;
    private final MutableLiveData<UiState<Boolean>> createState = new MutableLiveData<>();

    public TicketCreateViewModel(TicketRepository repository, String uid, String apartmentId) {
        this.repository = repository;
        this.uid = uid;
        this.apartmentId = apartmentId;
        this.ticketId = repository.newTicketId();
    }

    public LiveData<UiState<Boolean>> getCreateState() {
        return createState;
    }

    public boolean hasApartment() {
        return apartmentId != null && !apartmentId.trim().isEmpty();
    }

    public void create(String title, String description, String category, List<String> imageUrls) {
        if (isLoading() || !hasApartment()) {
            return;
        }

        Ticket ticket = new Ticket();
        ticket.setApartmentId(apartmentId);
        ticket.setCreatedBy(uid);
        ticket.setTitle(title);
        ticket.setDescription(description);
        ticket.setCategory(category);
        ticket.setImageUrls(new ArrayList<>(imageUrls));

        createState.setValue(UiState.loading());
        repository.create(ticketId, ticket, new DataCallback<String>() {
            @Override
            public void onSuccess(String ignored) {
                createState.setValue(UiState.success(Boolean.TRUE));
            }

            @Override
            public void onError(String message) {
                createState.setValue(UiState.error(message));
            }
        });
    }

    public void consumeCreateState() {
        createState.setValue(null);
    }

    private boolean isLoading() {
        UiState<Boolean> state = createState.getValue();
        return state != null && state.getStatus() == UiState.Status.LOADING;
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final TicketRepository repository;
        private final String uid;
        private final String apartmentId;

        public Factory(TicketRepository repository, String uid, String apartmentId) {
            this.repository = repository;
            this.uid = uid;
            this.apartmentId = apartmentId;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(TicketCreateViewModel.class)) {
                return modelClass.cast(new TicketCreateViewModel(repository, uid, apartmentId));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
