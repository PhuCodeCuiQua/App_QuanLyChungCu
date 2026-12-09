package com.example.quanlychungcu.feature.invoice.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public final class InvoiceResidentListActivity extends AppCompatActivity {

    private InvoiceResidentViewModel viewModel;
    private InvoiceResidentAdapter adapter;
    private String apartmentId;
    private RecyclerView invoiceList;
    private View loadingState;
    private View emptyState;
    private View errorState;
    private View previousPageButton;
    private View nextPageButton;
    private TextView apartmentLabel;
    private TextView emptyMessage;
    private TextView errorMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_invoice_resident_list);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.invoiceResidentRoot));

        initViews();
        setupList();
        setupActions();
        setupViewModel();
        loadInvoices();
    }

    private void initViews() {
        invoiceList = findViewById(R.id.rvInvoiceResident);
        loadingState = findViewById(R.id.invoiceResidentLoading);
        emptyState = findViewById(R.id.invoiceResidentEmpty);
        errorState = findViewById(R.id.invoiceResidentError);
        previousPageButton = findViewById(R.id.btnInvoiceResidentPrevious);
        nextPageButton = findViewById(R.id.btnInvoiceResidentNext);
        apartmentLabel = findViewById(R.id.tvInvoiceResidentApartment);
        emptyMessage = emptyState.findViewById(R.id.tvEmptyMessage);
        errorMessage = errorState.findViewById(R.id.tvErrorMessage);
        SessionManager sessionManager = ChungCuApp.from(this).getSessionManager();
        apartmentId = sessionManager.getApartmentId();
    }

    private void setupList() {
        adapter = new InvoiceResidentAdapter();
        invoiceList.setLayoutManager(new LinearLayoutManager(this));
        invoiceList.setAdapter(adapter);
    }

    private void setupActions() {
        findViewById(R.id.btnInvoiceResidentBack).setOnClickListener(view -> finish());
        MaterialButton retryButton = errorState.findViewById(R.id.btnRetry);
        retryButton.setOnClickListener(view -> loadInvoices());
        previousPageButton.setOnClickListener(view -> viewModel.previousInvoicesPage());
        nextPageButton.setOnClickListener(view -> viewModel.nextInvoicesPage());
    }

    private void setupViewModel() {
        InvoiceRepository repository = ChungCuApp.from(this).getInvoiceRepository();
        viewModel = new ViewModelProvider(this,
                new InvoiceResidentViewModel.Factory(repository)).get(InvoiceResidentViewModel.class);
        viewModel.getInvoicesState().observe(this, this::renderState);
    }

    private void loadInvoices() {
        if (apartmentId == null || apartmentId.trim().isEmpty()) {
            apartmentLabel.setVisibility(View.GONE);
            viewModel.loadInvoices(null);
            return;
        }
        apartmentLabel.setVisibility(View.VISIBLE);
        apartmentLabel.setText(getString(R.string.invoice_resident_apartment, apartmentId));
        viewModel.loadInvoices(apartmentId);
    }

    private void renderState(UiState<List<Invoice>> state) {
        hideAllStates();
        previousPageButton.setVisibility(viewModel.hasPreviousPage() ? View.VISIBLE : View.GONE);
        nextPageButton.setVisibility(View.GONE);
        switch (state.getStatus()) {
            case LOADING:
                loadingState.setVisibility(View.VISIBLE);
                break;
            case EMPTY:
                emptyMessage.setText(R.string.invoice_resident_empty);
                emptyState.setVisibility(View.VISIBLE);
                break;
            case SUCCESS:
                adapter.submitList(state.getData());
                invoiceList.setVisibility(View.VISIBLE);
                nextPageButton.setVisibility(viewModel.hasNextPage(state.getData())
                        ? View.VISIBLE : View.GONE);
                break;
            case ERROR:
                showError(state.getMessage());
                break;
        }
    }

    private void hideAllStates() {
        loadingState.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);
        errorState.setVisibility(View.GONE);
        invoiceList.setVisibility(View.GONE);
    }

    private void showError(String errorCode) {
        if (InvoiceResidentViewModel.ERR_APARTMENT_NOT_ASSIGNED.equals(errorCode)) {
            errorMessage.setText(R.string.invoice_error_apartment_not_assigned);
        } else {
            errorMessage.setText(R.string.invoice_error_load);
        }
        errorState.setVisibility(View.VISIBLE);
    }
}