package com.example.quanlychungcu.feature.ticket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.core.model.TicketStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

public final class TicketAdminListActivity extends AppCompatActivity {
    private TicketAdminListViewModel viewModel;
    private TicketAdminAdapter adapter;
    private ActivityResultLauncher<Intent> detailLauncher;
    private ChipGroup filterGroup;
    private RecyclerView ticketList;
    private View loadingView;
    private View emptyView;
    private View errorView;
    private TextView emptyMessage;
    private TextView errorMessage;
    private String selectedStatus = TicketStatus.OPEN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        setupToolbar();
        setupFilter();
        setupList();
        observeViewModel();
        loadData();
    }

    private void initViews() {
        setContentView(R.layout.activity_ticket_admin_list);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.layoutTicketAdminListRoot));

        filterGroup = findViewById(R.id.chipGroupTicketAdminStatus);
        ticketList = findViewById(R.id.rvTicketAdminList);
        loadingView = findViewById(R.id.viewLoading);
        emptyView = findViewById(R.id.viewEmpty);
        errorView = findViewById(R.id.viewError);
        emptyMessage = findViewById(R.id.tvEmptyMessage);
        errorMessage = findViewById(R.id.tvErrorMessage);

        TicketAdminListViewModel.Factory factory = new TicketAdminListViewModel.Factory(
                ChungCuApp.from(this).getTicketRepository());
        viewModel = new ViewModelProvider(this, factory).get(TicketAdminListViewModel.class);
    }

    private void setupToolbar() {
        findViewById(R.id.btnTicketAdminListBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(view -> loadData());
        detailLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        loadData();
                    }
                });
    }

    private void setupFilter() {
        filterGroup.setSingleSelection(true);
        filterGroup.setSelectionRequired(true);
        filterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            String status = statusForChip(checkedIds.get(0));
            if (status != null && !status.equals(selectedStatus)) {
                selectedStatus = status;
                loadData();
            }
        });
        filterGroup.check(R.id.chipTicketAdminOpen);
    }

    private void setupList() {
        adapter = new TicketAdminAdapter(this::openTicketDetail);
        ticketList.setLayoutManager(new LinearLayoutManager(this));
        ticketList.setAdapter(adapter);
    }

    private void observeViewModel() {
        viewModel.getTickets().observe(this, this::renderTickets);
    }

    private void loadData() {
        viewModel.loadTickets(selectedStatus);
    }

    private void renderTickets(UiState<List<Ticket>> state) {
        if (state == null) {
            return;
        }
        boolean success = state.getStatus() == UiState.Status.SUCCESS;
        ticketList.setVisibility(success ? View.VISIBLE : View.GONE);
        loadingView.setVisibility(
                state.getStatus() == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        emptyView.setVisibility(
                state.getStatus() == UiState.Status.EMPTY ? View.VISIBLE : View.GONE);
        errorView.setVisibility(
                state.getStatus() == UiState.Status.ERROR ? View.VISIBLE : View.GONE);

        if (success) {
            adapter.submitTickets(state.getData());
        } else if (state.getStatus() == UiState.Status.EMPTY) {
            emptyMessage.setText(getString(
                    R.string.ticket_admin_empty_status, statusLabel(selectedStatus)));
        } else if (state.getStatus() == UiState.Status.ERROR) {
            errorMessage.setText(state.getMessage() == null
                    ? getString(R.string.ticket_admin_error_default)
                    : state.getMessage());
        }
    }

    private void openTicketDetail(Ticket ticket) {
        if (ticket == null || ticket.getId() == null || ticket.getId().trim().isEmpty()) {
            errorMessage.setText(R.string.ticket_admin_error_missing_ticket);
            errorView.setVisibility(View.VISIBLE);
            ticketList.setVisibility(View.GONE);
            return;
        }
        Intent intent = new Intent(this, TicketAdminDetailActivity.class);
        intent.putExtra(IntentKeys.EXTRA_TICKET, ticket);
        detailLauncher.launch(intent);
    }

    private String statusForChip(int chipId) {
        if (chipId == R.id.chipTicketAdminOverdue) return TicketAdminListViewModel.OVERDUE;
        if (chipId == R.id.chipTicketAdminOpen) {
            return TicketStatus.OPEN;
        }
        if (chipId == R.id.chipTicketAdminInProgress) {
            return TicketStatus.IN_PROGRESS;
        }
        if (chipId == R.id.chipTicketAdminResolved) {
            return TicketStatus.RESOLVED;
        }
        return null;
    }

    private String statusLabel(String status) {
        if (TicketAdminListViewModel.OVERDUE.equals(status)) return getString(R.string.ticket_overdue);
        if (TicketStatus.OPEN.equals(status)) {
            return getString(R.string.ticket_status_open);
        }
        if (TicketStatus.IN_PROGRESS.equals(status)) {
            return getString(R.string.ticket_status_in_progress);
        }
        if (TicketStatus.RESOLVED.equals(status)) {
            return getString(R.string.ticket_status_resolved);
        }
        return status;
    }
}
