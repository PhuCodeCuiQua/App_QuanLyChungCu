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
import com.example.quanlychungcu.feature.ticket.model.TicketEvent;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

public final class TicketDetailViewModel extends ViewModel {
    private final TicketRepository repository;
    private final String uid;
    private final String ticketId;
    private final MutableLiveData<UiState<Ticket>> ticket = new MutableLiveData<>();
    private final MutableLiveData<UiState<List<TicketEvent>>> history = new MutableLiveData<>();
    private ListenerRegistration historyListener;
    private ListenerRegistration listenerRegistration;
    private int listenGeneration;

    public TicketDetailViewModel(TicketRepository repository, String uid, String ticketId) {
        this.repository = repository;
        this.uid = uid;
        this.ticketId = ticketId;
    }

    public LiveData<UiState<Ticket>> getTicket() {
        return ticket;
    }

    public LiveData<UiState<List<TicketEvent>>> getHistory() { return history; }

    public void loadTicket() {
        removeListener();
        int generation = ++listenGeneration;
        ticket.setValue(UiState.loading());
        if (uid == null || uid.trim().isEmpty()
                || ticketId == null || ticketId.trim().isEmpty()) {
            ticket.setValue(UiState.error(null));
            return;
        }

        history.setValue(UiState.loading());
        historyListener = repository.listenHistory(ticketId, new DataCallback<List<TicketEvent>>() {
            @Override public void onSuccess(List<TicketEvent> events) {
                if (generation == listenGeneration) {
                    history.setValue(events.isEmpty() ? UiState.empty() : UiState.success(events));
                }
            }

            @Override public void onError(String message) {
                if (generation == listenGeneration) history.setValue(UiState.error(message));
            }
        });

        listenerRegistration = repository.listenMyTickets(uid, new DataCallback<List<Ticket>>() {
            @Override
            public void onSuccess(List<Ticket> tickets) {
                if (generation != listenGeneration) {
                    return;
                }
                if (tickets != null) {
                    for (Ticket item : tickets) {
                        if (ticketId.equals(item.getId())) {
                            ticket.setValue(UiState.success(item));
                            return;
                        }
                    }
                }
                ticket.setValue(UiState.error(null));
            }

            @Override
            public void onError(String message) {
                if (generation == listenGeneration) {
                    ticket.setValue(UiState.error(message));
                }
            }
        });
    }

    private void removeListener() {
        if (historyListener != null) {
            historyListener.remove();
            historyListener = null;
        }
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
        private final String ticketId;

        public Factory(TicketRepository repository, String uid, String ticketId) {
            this.repository = repository;
            this.uid = uid;
            this.ticketId = ticketId;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(TicketDetailViewModel.class)) {
                return modelClass.cast(new TicketDetailViewModel(repository, uid, ticketId));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
