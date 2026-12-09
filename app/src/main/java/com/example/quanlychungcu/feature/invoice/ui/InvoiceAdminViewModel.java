package com.example.quanlychungcu.feature.invoice.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class InvoiceAdminViewModel extends ViewModel {

    public static final String ERR_INVALID_PERIOD = "ERR_INVALID_PERIOD";
    private static final Pattern PERIOD_PATTERN = Pattern.compile("[0-9]{4}-(0[1-9]|1[0-2])");

    private final InvoiceRepository invoiceRepository;
    private final ApartmentRepository apartmentRepository;
    private final MutableLiveData<UiState<List<Invoice>>> invoicesState = new MutableLiveData<>();
    private final MutableLiveData<UiState<List<Apartment>>> apartmentsState = new MutableLiveData<>();
    private final MutableLiveData<UiState<String>> actionState = new MutableLiveData<>();
    private final List<String> pageCursors = new ArrayList<>();
    private String selectedPeriod;
    private int invoiceRequestGeneration;

    public InvoiceAdminViewModel(InvoiceRepository invoiceRepository,
                                 ApartmentRepository apartmentRepository) {
        this.invoiceRepository = invoiceRepository;
        this.apartmentRepository = apartmentRepository;
    }

    public LiveData<UiState<List<Invoice>>> getInvoicesState() {
        return invoicesState;
    }

    public LiveData<UiState<List<Apartment>>> getApartmentsState() {
        return apartmentsState;
    }

    public LiveData<UiState<String>> getActionState() {
        return actionState;
    }

    public boolean hasPreviousPage() {
        return !pageCursors.isEmpty();
    }

    public boolean hasNextPage(List<Invoice> invoices) {
        return invoices != null && invoices.size() == InvoiceRepository.ADMIN_INVOICE_PAGE_SIZE;
    }

    public void loadApartments() {
        UiState<List<Apartment>> currentState = apartmentsState.getValue();
        if (currentState != null && currentState.getStatus() == UiState.Status.LOADING) {
            return;
        }
        apartmentsState.setValue(UiState.loading());
        apartmentRepository.listActive(null, new DataCallback<List<Apartment>>() {
            @Override
            public void onSuccess(List<Apartment> apartments) {
                apartmentsState.setValue(apartments.isEmpty()
                        ? UiState.empty()
                        : UiState.success(apartments));
            }

            @Override
            public void onError(String errorCode) {
                apartmentsState.setValue(UiState.error(errorCode));
            }
        });
    }

    public void loadInvoices(String period) {
        if (period == null || !PERIOD_PATTERN.matcher(period).matches()) {
            invoiceRequestGeneration++;
            pageCursors.clear();
            invoicesState.setValue(UiState.error(ERR_INVALID_PERIOD));
            return;
        }
        selectedPeriod = period;
        pageCursors.clear();
        loadInvoicePage(null);
    }

    public void nextInvoicesPage() {
        UiState<List<Invoice>> current = invoicesState.getValue();
        if (current == null || current.getStatus() != UiState.Status.SUCCESS
                || !hasNextPage(current.getData()) || isInvoicesLoading()) {
            return;
        }
        String afterApartmentId = current.getData().get(current.getData().size() - 1).getApartmentId();
        pageCursors.add(afterApartmentId);
        loadInvoicePage(afterApartmentId);
    }

    public void previousInvoicesPage() {
        if (!hasPreviousPage() || isInvoicesLoading()) {
            return;
        }
        pageCursors.remove(pageCursors.size() - 1);
        String afterApartmentId = pageCursors.isEmpty() ? null : pageCursors.get(pageCursors.size() - 1);
        loadInvoicePage(afterApartmentId);
    }

    private void loadInvoicePage(String afterApartmentId) {
        int generation = ++invoiceRequestGeneration;
        invoicesState.setValue(UiState.loading());
        invoiceRepository.getInvoicesForPeriod(selectedPeriod, afterApartmentId,
                new DataCallback<List<Invoice>>() {
            @Override
            public void onSuccess(List<Invoice> invoices) {
                if (generation != invoiceRequestGeneration) {
                    return;
                }
                invoicesState.setValue(invoices.isEmpty()
                        ? UiState.empty()
                        : UiState.success(invoices));
            }

            @Override
            public void onError(String errorCode) {
                if (generation == invoiceRequestGeneration) {
                    invoicesState.setValue(UiState.error(errorCode));
                }
            }
        });
    }

    private boolean isInvoicesLoading() {
        UiState<List<Invoice>> current = invoicesState.getValue();
        return current != null && current.getStatus() == UiState.Status.LOADING;
    }

    public void createInvoice(Invoice invoice) {
        if (isActionLoading()) {
            return;
        }
        actionState.setValue(UiState.loading());
        invoiceRepository.createInvoice(invoice, new DataCallback<String>() {
            @Override
            public void onSuccess(String invoiceId) {
                actionState.setValue(UiState.success(invoiceId));
            }

            @Override
            public void onError(String errorCode) {
                actionState.setValue(UiState.error(errorCode));
            }
        });
    }

    public void markPaid(String invoiceId) {
        if (isActionLoading()) {
            return;
        }
        actionState.setValue(UiState.loading());
        invoiceRepository.markPaid(invoiceId, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                actionState.setValue(UiState.success(invoiceId));
            }

            @Override
            public void onError(String errorCode) {
                actionState.setValue(UiState.error(errorCode));
            }
        });
    }

    public void consumeActionState() {
        actionState.setValue(null);
    }

    private boolean isActionLoading() {
        UiState<String> state = actionState.getValue();
        return state != null && state.getStatus() == UiState.Status.LOADING;
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final InvoiceRepository invoiceRepository;
        private final ApartmentRepository apartmentRepository;

        public Factory(InvoiceRepository invoiceRepository, ApartmentRepository apartmentRepository) {
            this.invoiceRepository = invoiceRepository;
            this.apartmentRepository = apartmentRepository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(InvoiceAdminViewModel.class)) {
                return modelClass.cast(new InvoiceAdminViewModel(invoiceRepository, apartmentRepository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}