package com.example.quanlychungcu.feature.invoice.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;
import com.example.quanlychungcu.feature.ticket.data.TicketRepository;

import java.text.NumberFormat;
import java.util.Locale;

public final class DashboardActivity extends AppCompatActivity {

    private DashboardViewModel viewModel;
    private View loadingState;
    private View errorState;
    private View summaryState;
    private TextView receivableValue;
    private TextView paidValue;
    private TextView debtValue;
    private TextView inProgressValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAdminSession()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_dashboard);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.dashboardRoot));
        initViews();
        setupViewModel();
        setupActions();
        viewModel.load();
    }

    private boolean hasAdminSession() {
        SessionManager session = ChungCuApp.from(this).getSessionManager();
        return session.isSignedIn() && session.hasSession()
                && Role.ADMIN.equals(session.getRole())
                && UserStatus.ACTIVE.equals(session.getStatus());
    }

    private void initViews() {
        loadingState = findViewById(R.id.dashboardLoading);
        errorState = findViewById(R.id.dashboardError);
        summaryState = findViewById(R.id.dashboardSummary);
        receivableValue = findViewById(R.id.tvDashboardReceivable);
        paidValue = findViewById(R.id.tvDashboardPaid);
        debtValue = findViewById(R.id.tvDashboardDebt);
        inProgressValue = findViewById(R.id.tvDashboardTickets);
    }

    private void setupViewModel() {
        InvoiceRepository invoiceRepository = ChungCuApp.from(this).getInvoiceRepository();
        TicketRepository ticketRepository = ChungCuApp.from(this).getTicketRepository();
        viewModel = new ViewModelProvider(this,
                new DashboardViewModel.Factory(invoiceRepository, ticketRepository))
                .get(DashboardViewModel.class);
        viewModel.getSummaryState().observe(this, this::renderSummary);
    }

    private void setupActions() {
        findViewById(R.id.btnDashboardBack).setOnClickListener(view -> finish());
        errorState.findViewById(R.id.btnRetry).setOnClickListener(view -> viewModel.load());
    }

    private void renderSummary(UiState<DashboardViewModel.DashboardSummary> state) {
        loadingState.setVisibility(View.GONE);
        errorState.setVisibility(View.GONE);
        summaryState.setVisibility(View.GONE);

        if (state.getStatus() == UiState.Status.LOADING) {
            loadingState.setVisibility(View.VISIBLE);
        } else if (state.getStatus() == UiState.Status.ERROR) {
            errorState.setVisibility(View.VISIBLE);
        } else if (state.getStatus() == UiState.Status.SUCCESS) {
            DashboardViewModel.DashboardSummary summary = state.getData();
            Locale locale = Locale.forLanguageTag("vi-VN");
            NumberFormat formatter = NumberFormat.getInstance(locale);
            receivableValue.setText(formatter.format(summary.getTotalReceivableVnd()) + " đ");
            paidValue.setText(formatter.format(summary.getTotalPaidVnd()) + " đ");
            debtValue.setText(formatter.format(summary.getTotalDebtVnd()) + " đ");
            inProgressValue.setText(String.valueOf(summary.getInProgressTickets()));
            summaryState.setVisibility(View.VISIBLE);
        }
    }
}
