package com.example.quanlychungcu.feature.invoice.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import com.example.quanlychungcu.core.model.TicketStatus;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;
import com.example.quanlychungcu.feature.ticket.data.TicketRepository;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public final class DashboardViewModel extends ViewModel {

    public static final String ERR_LOAD = "ERR_LOAD";

    private final InvoiceRepository invoiceRepository;
    private final TicketRepository ticketRepository;
    private final MutableLiveData<UiState<DashboardSummary>> summaryState = new MutableLiveData<>();

    public DashboardViewModel(InvoiceRepository invoiceRepository, TicketRepository ticketRepository) {
        this.invoiceRepository = invoiceRepository;
        this.ticketRepository = ticketRepository;
    }

    public LiveData<UiState<DashboardSummary>> getSummaryState() {
        return summaryState;
    }

    public void load() {
        UiState<DashboardSummary> current = summaryState.getValue();
        if (current != null && current.getStatus() == UiState.Status.LOADING) {
            return;
        }

        summaryState.setValue(UiState.loading());
        String[] periods = lastTwelvePeriods();
        DashboardSummary summary = new DashboardSummary();
        final int[] invoiceLoadsRemaining = {periods.length};
        final boolean[] invoiceLoadFailed = {false};

        for (String period : periods) {
            invoiceRepository.getAllInvoicesForPeriod(period, new DataCallback<List<Invoice>>() {
                @Override
                public void onSuccess(List<Invoice> invoices) {
                    if (invoices != null) {
                        for (Invoice invoice : invoices) {
                            summary.totalReceivableVnd += invoice.getTotalVnd();
                            if (InvoiceStatus.PAID.equals(invoice.getStatus())) {
                                summary.totalPaidVnd += invoice.getTotalVnd();
                            } else if (InvoiceStatus.UNPAID.equals(invoice.getStatus())) {
                                summary.totalDebtVnd += invoice.getTotalVnd();
                            }
                        }
                    }
                    invoiceLoadsRemaining[0]--;
                    if (invoiceLoadsRemaining[0] == 0) {
                        if (invoiceLoadFailed[0]) {
                            summaryState.setValue(UiState.error(ERR_LOAD));
                        } else {
                            loadInProgressTickets(summary);
                        }
                    }
                }

                @Override
                public void onError(String errorCode) {
                    invoiceLoadFailed[0] = true;
                    invoiceLoadsRemaining[0]--;
                    if (invoiceLoadsRemaining[0] == 0) {
                        summaryState.setValue(UiState.error(ERR_LOAD));
                    }
                }
            });
        }
    }

    private void loadInProgressTickets(DashboardSummary summary) {
        ticketRepository.countTicketsByStatus(TicketStatus.IN_PROGRESS,
                new DataCallback<Long>() {
                    @Override
                    public void onSuccess(Long count) {
                        summary.inProgressTickets = count;
                        summaryState.setValue(UiState.success(summary));
                    }

                    @Override
                    public void onError(String errorCode) {
                        summaryState.setValue(UiState.error(ERR_LOAD));
                    }
                });
    }

    private String[] lastTwelvePeriods() {
        String[] periods = new String[12];
        Calendar calendar = Calendar.getInstance();
        for (int index = 0; index < periods.length; index++) {
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH) + 1;
            periods[index] = String.format(Locale.US, "%04d-%02d", year, month);
            calendar.add(Calendar.MONTH, -1);
        }
        return periods;
    }

    public static final class DashboardSummary {
        private long totalReceivableVnd;
        private long totalPaidVnd;
        private long totalDebtVnd;
        private long inProgressTickets;

        public long getTotalReceivableVnd() {
            return totalReceivableVnd;
        }

        public long getTotalPaidVnd() {
            return totalPaidVnd;
        }

        public long getTotalDebtVnd() {
            return totalDebtVnd;
        }

        public long getInProgressTickets() {
            return inProgressTickets;
        }
    }

    public static final class Factory implements ViewModelProvider.Factory {
        private final InvoiceRepository invoiceRepository;
        private final TicketRepository ticketRepository;

        public Factory(InvoiceRepository invoiceRepository, TicketRepository ticketRepository) {
            this.invoiceRepository = invoiceRepository;
            this.ticketRepository = ticketRepository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(DashboardViewModel.class)) {
                return modelClass.cast(new DashboardViewModel(invoiceRepository, ticketRepository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
