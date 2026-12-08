package com.example.quanlychungcu.feature.invoice.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;

import java.util.List;

public final class InvoiceResidentViewModel extends ViewModel {

    public static final String ERR_APARTMENT_NOT_ASSIGNED = "ERR_APARTMENT_NOT_ASSIGNED";

    private final InvoiceRepository repository;
    private final MutableLiveData<UiState<List<Invoice>>> invoicesState = new MutableLiveData<>();

    public InvoiceResidentViewModel(InvoiceRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState<List<Invoice>>> getInvoicesState() {
        return invoicesState;
    }

    public void loadInvoices(String apartmentId) {
        UiState<List<Invoice>> currentState = invoicesState.getValue();
        if (currentState != null && currentState.getStatus() == UiState.Status.LOADING) {
            return;
        }
        if (apartmentId == null || apartmentId.trim().isEmpty()) {
            invoicesState.setValue(UiState.error(ERR_APARTMENT_NOT_ASSIGNED));
            return;
        }

        invoicesState.setValue(UiState.loading());
        repository.getResidentInvoices(apartmentId, new DataCallback<List<Invoice>>() {
            @Override
            public void onSuccess(List<Invoice> invoices) {
                invoicesState.setValue(invoices.isEmpty()
                        ? UiState.empty()
                        : UiState.success(invoices));
            }

            @Override
            public void onError(String errorCode) {
                invoicesState.setValue(UiState.error(errorCode));
            }
        });
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final InvoiceRepository repository;

        public Factory(InvoiceRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(InvoiceResidentViewModel.class)) {
                return modelClass.cast(new InvoiceResidentViewModel(repository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}