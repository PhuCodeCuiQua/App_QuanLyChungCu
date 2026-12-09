package com.example.quanlychungcu.feature.ticket.ui;

import android.content.Intent;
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
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.core.ui.InsetsHelper;

import java.util.List;

public final class TicketListActivity extends AppCompatActivity {
    private TicketListViewModel viewModel;
    private TicketAdapter adapter;
    private RecyclerView ticketList;
    private View loadingView;
    private View emptyView;
    private View errorView;
    private TextView emptyMessage;
    private TextView errorMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        setupToolbar();
        setupList();
        observeViewModel();
        loadData();
    }

    private void initViews() {
        setContentView(R.layout.activity_ticket_list);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.layoutTicketListRoot));

        loadingView = findViewById(R.id.viewLoading);
        emptyView = findViewById(R.id.viewEmpty);
        errorView = findViewById(R.id.viewError);
        emptyMessage = findViewById(R.id.tvEmptyMessage);
        errorMessage = findViewById(R.id.tvErrorMessage);
        ticketList = findViewById(R.id.rvTicketList);
        emptyMessage.setText(R.string.ticket_list_empty);

        SessionManager sessionManager = ChungCuApp.from(this).getSessionManager();
        TicketListViewModel.Factory factory = new TicketListViewModel.Factory(
                ChungCuApp.from(this).getTicketRepository(), sessionManager.getUid());
        viewModel = new ViewModelProvider(this, factory).get(TicketListViewModel.class);
    }

    private void setupToolbar() {
        findViewById(R.id.btnTicketListBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnTicketListCreate).setOnClickListener(view ->
                Routes.open(this, Routes.TICKET_CREATE));
        findViewById(R.id.btnRetry).setOnClickListener(view -> loadData());
    }

    private void setupList() {
        adapter = new TicketAdapter(this::openTicketDetail);
        ticketList.setLayoutManager(new LinearLayoutManager(this));
        ticketList.setAdapter(adapter);
    }

    private void observeViewModel() {
        viewModel.getTickets().observe(this, this::renderTickets);
    }

    private void loadData() {
        viewModel.loadTickets();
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
        } else if (state.getStatus() == UiState.Status.ERROR) {
            errorMessage.setText(state.getMessage() == null
                    ? getString(R.string.ticket_error_default)
                    : state.getMessage());
        }
    }

    private void openTicketDetail(String ticketId) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            errorMessage.setText(R.string.ticket_error_missing_id);
            errorView.setVisibility(View.VISIBLE);
            ticketList.setVisibility(View.GONE);
            return;
        }
        Intent intent = new Intent(this, TicketDetailActivity.class);
        intent.putExtra(IntentKeys.EXTRA_TICKET_ID, ticketId);
        startActivity(intent);
    }
}
