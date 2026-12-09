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

import java.util.ArrayList;
import java.util.List;

public final class InvoiceResidentViewModel extends ViewModel {

    public static final String ERR_APARTMENT_NOT_ASSIGNED = "ERR_APARTMENT_NOT_ASSIGNED";

    private final InvoiceRepository repository;
    private final MutableLiveData<UiState<List<Invoice>>> invoicesState = new MutableLiveData<>();
    private final List<String> pageCursors = new ArrayList<>();
    private String apartmentId;
    private int requestGeneration;

    public InvoiceResidentViewModel(InvoiceRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState<List<Invoice>>> getInvoicesState() {
        return invoicesState;
    }

    public boolean hasPreviousPage() {
        return !pageCursors.isEmpty();
    }

    public boolean hasNextPage(List<Invoice> invoices) {
        return invoices != null && invoices.size() == InvoiceRepository.RESIDENT_INVOICE_PAGE_SIZE;
    }

    public void loadInvoices(String apartmentId) {
        if (apartmentId == null || apartmentId.trim().isEmpty()) {
            requestGeneration++;
            pageCursors.clear();
            invoicesState.setValue(UiState.error(ERR_APARTMENT_NOT_ASSIGNED));
            return;
        }

        this.apartmentId = apartmentId;
        pageCursors.clear();
        loadInvoicePage(null);
    }

    public void nextInvoicesPage() {
        UiState<List<Invoice>> current = invoicesState.getValue();
        if (current == null || current.getStatus() != UiState.Status.SUCCESS
                || !hasNextPage(current.getData()) || isLoading()) {
            return;
        }
        String afterPeriod = current.getData().get(current.getData().size() - 1).getPeriod();
        pageCursors.add(afterPeriod);
        loadInvoicePage(afterPeriod);
    }

    public void previousInvoicesPage() {
        if (!hasPreviousPage() || isLoading()) {
            return;
        }
        pageCursors.remove(pageCursors.size() - 1);
        String afterPeriod = pageCursors.isEmpty() ? null : pageCursors.get(pageCursors.size() - 1);
        loadInvoicePage(afterPeriod);
    }

    private void loadInvoicePage(String afterPeriod) {
        int generation = ++requestGeneration;
        invoicesState.setValue(UiState.loading());
        repository.getResidentInvoices(apartmentId, afterPeriod, new DataCallback<List<Invoice>>() {
            @Override
            public void onSuccess(List<Invoice> invoices) {
                if (generation != requestGeneration) {
                    return;
                }
                invoicesState.setValue(invoices.isEmpty()
                        ? UiState.empty()
                        : UiState.success(invoices));
            }

            @Override
            public void onError(String errorCode) {
                if (generation == requestGeneration) {
                    invoicesState.setValue(UiState.error(errorCode));
                }
            }
        });
    }

    private boolean isLoading() {
        UiState<List<Invoice>> current = invoicesState.getValue();
        return current != null && current.getStatus() == UiState.Status.LOADING;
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