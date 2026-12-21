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

import java.util.List;

public final class TicketAdminListViewModel extends ViewModel {
    public static final String OVERDUE = "OVERDUE";
    private final TicketRepository repository;
    private final MutableLiveData<UiState<List<Ticket>>> tickets = new MutableLiveData<>();
    private int requestGeneration;

    public TicketAdminListViewModel(TicketRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState<List<Ticket>>> getTickets() {
        return tickets;
    }

    public void loadTickets(String status) {
        int generation = ++requestGeneration;
        tickets.setValue(UiState.loading());
        if (status == null || status.trim().isEmpty()) {
            tickets.setValue(UiState.error(null));
            return;
        }

        DataCallback<List<Ticket>> callback = new DataCallback<List<Ticket>>() {
            @Override
            public void onSuccess(List<Ticket> items) {
                if (generation != requestGeneration) {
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
                if (generation == requestGeneration) {
                    tickets.setValue(UiState.error(message));
                }
            }
        };
        if (OVERDUE.equals(status)) repository.getOverdueTickets(callback);
        else repository.getTicketsByStatus(status, callback);
    }

    public static final class Factory implements ViewModelProvider.Factory {
        public static final String OVERDUE = "OVERDUE";
    private final TicketRepository repository;

        public Factory(TicketRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(TicketAdminListViewModel.class)) {
                return modelClass.cast(new TicketAdminListViewModel(repository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
