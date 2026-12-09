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
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

public final class TicketListViewModel extends ViewModel {
    private final TicketRepository repository;
    private final String uid;
    private final MutableLiveData<UiState<List<Ticket>>> tickets = new MutableLiveData<>();
    private ListenerRegistration listenerRegistration;
    private int listenGeneration;

    public TicketListViewModel(TicketRepository repository, String uid) {
        this.repository = repository;
        this.uid = uid;
    }

    public LiveData<UiState<List<Ticket>>> getTickets() {
        return tickets;
    }

    public void loadTickets() {
        removeListener();
        int generation = ++listenGeneration;
        tickets.setValue(UiState.loading());
        if (uid == null || uid.trim().isEmpty()) {
            tickets.setValue(UiState.error(null));
            return;
        }

        listenerRegistration = repository.listenMyTickets(uid, new DataCallback<List<Ticket>>() {
            @Override
            public void onSuccess(List<Ticket> items) {
                if (generation != listenGeneration) {
                    return;
                }
                if (items == null) {
                    tickets.setValue(UiState.error(null));
                } else {
                    tickets.setValue(items.isEmpty()
                            ? UiState.empty()
                            : UiState.success(items));
                }
            }

            @Override
            public void onError(String message) {
                if (generation == listenGeneration) {
                    tickets.setValue(UiState.error(message));
                }
            }
        });
    }

    private void removeListener() {
        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
    }

    @Override
    protected void onCleared() {
        listenGeneration++;
        removeListener();
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final TicketRepository repository;
        private final String uid;

        public Factory(TicketRepository repository, String uid) {
            this.repository = repository;
            this.uid = uid;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(TicketListViewModel.class)) {
                return modelClass.cast(new TicketListViewModel(repository, uid));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
