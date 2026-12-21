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
import com.example.quanlychungcu.feature.ticket.model.TicketStatusTransition;

public final class TicketAdminDetailViewModel extends ViewModel {
    public static final String ASSIGNED = "ASSIGNED";
    private final TicketRepository repository;
    private final Ticket ticket;
    private final MutableLiveData<UiState<Ticket>> ticketState = new MutableLiveData<>();
    private final MutableLiveData<UiState<String>> actionState = new MutableLiveData<>();

    public TicketAdminDetailViewModel(TicketRepository repository, Ticket ticket) {
        this.repository = repository;
        this.ticket = ticket;
        ticketState.setValue(UiState.success(ticket));
    }

    public LiveData<UiState<Ticket>> getTicketState() {
        return ticketState;
    }

    public LiveData<UiState<String>> getActionState() {
        return actionState;
    }

    public void advanceStatus(String resolution) {
        if (isUpdating() || ticket == null) {
            return;
        }

        String currentStatus = ticket.getStatus();
        String nextStatus = TicketStatusTransition.nextStatus(currentStatus);
        if (nextStatus == null) {
            return;
        }

        String nextResolution = ticket.getResolution();
        if (TicketStatusTransition.isResolutionRequired(nextStatus)) {
            nextResolution = resolution == null ? null : resolution.trim();
        }
        if (!TicketStatusTransition.isValidUpdate(currentStatus, nextStatus, nextResolution)) {
            return;
        }

        if (ticket.getId() == null || ticket.getId().trim().isEmpty()) {
            actionState.setValue(UiState.error(null));
            return;
        }

        String resolutionToSave = nextResolution;
        actionState.setValue(UiState.loading());
        repository.updateStatus(ticket.getId(), nextStatus, resolutionToSave,
                new DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void ignored) {
                        ticket.setStatus(nextStatus);
                        ticket.setResolution(resolutionToSave);
                        ticketState.setValue(UiState.success(ticket));
                        actionState.setValue(UiState.success(nextStatus));
                    }

                    @Override
                    public void onError(String message) {
                        actionState.setValue(UiState.error(message));
                    }
                });
    }

    public void assign(String assignee, java.util.Date dueAt) {
        if (isUpdating() || ticket == null || ticket.getId() == null) return;
        actionState.setValue(UiState.loading());
        repository.assign(ticket.getId(), assignee, dueAt, new DataCallback<Void>() {
            @Override public void onSuccess(Void ignored) {
                ticket.setAssignee(assignee);
                ticket.setDueAt(dueAt);
                ticketState.setValue(UiState.success(ticket));
                actionState.setValue(UiState.success(ASSIGNED));
            }

            @Override public void onError(String message) {
                actionState.setValue(UiState.error(message));
            }
        });
    }

    public void consumeActionState() {
        actionState.setValue(null);
    }

    private boolean isUpdating() {
        UiState<String> state = actionState.getValue();
        return state != null && state.getStatus() == UiState.Status.LOADING;
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final TicketRepository repository;
        private final Ticket ticket;

        public Factory(TicketRepository repository, Ticket ticket) {
            this.repository = repository;
            this.ticket = ticket;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(TicketAdminDetailViewModel.class)) {
                return modelClass.cast(new TicketAdminDetailViewModel(repository, ticket));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
