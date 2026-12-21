package com.example.quanlychungcu.feature.announcement.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Announcement;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.ConfirmDialog;
import com.example.quanlychungcu.core.ui.InsetsHelper;

public final class AnnouncementAdminListActivity extends AppCompatActivity
        implements AnnouncementAdminAdapter.OnAnnouncementActionListener {
    private AnnouncementAdminViewModel viewModel;
    private AnnouncementAdminAdapter adapter;
    private ActivityResultLauncher<Intent> editorLauncher;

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
        setContentView(R.layout.activity_announcement_admin_list);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.announcementAdminRoot));
        ((TextView) findViewById(R.id.tvEmptyMessage))
                .setText(R.string.announcement_empty_admin);

        AnnouncementAdminViewModel.Factory factory = new AnnouncementAdminViewModel.Factory(
                ChungCuApp.from(this).getAnnouncementRepository(getApplicationContext()));
        viewModel = new ViewModelProvider(this, factory).get(AnnouncementAdminViewModel.class);
    }

    private void setupToolbar() {
        editorLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> loadData());
        findViewById(R.id.btnAnnouncementAdminCreate).setOnClickListener(view ->
                editorLauncher.launch(new Intent(this, AnnouncementEditActivity.class)));
        findViewById(R.id.btnAnnouncementAdminBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(view -> loadData());
    }

    private NewsSearch search;

    private void setupList() {
        RecyclerView list = findViewById(R.id.rvAnnouncementAdmin);
        adapter = new AnnouncementAdminAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        search = new NewsSearch(this, rows -> adapter.submitList(rows, () -> list.scrollToPosition(0)));
    }

    private void observeViewModel() {
        viewModel.getAnnouncements().observe(this, this::renderAnnouncements);
        viewModel.getDeleteState().observe(this, this::renderDeleteState);
    }

    private void loadData() {
        SessionManager session = ChungCuApp.from(this).getSessionManager();
        if (!session.isSignedIn() || !session.hasSession()
                || !Role.ADMIN.equals(session.getRole())
                || !UserStatus.ACTIVE.equals(session.getStatus())) {
            finish();
            return;
        }
        viewModel.loadAnnouncements();
    }

    private void renderAnnouncements(UiState<java.util.List<Announcement>> state) {
        if (state == null) {
            return;
        }
        boolean success = state.getStatus() == UiState.Status.SUCCESS;
        findViewById(R.id.rvAnnouncementAdmin).setVisibility(success ? View.VISIBLE : View.GONE);
        findViewById(R.id.viewLoading).setVisibility(
                state.getStatus() == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        findViewById(R.id.viewEmpty).setVisibility(
                state.getStatus() == UiState.Status.EMPTY ? View.VISIBLE : View.GONE);
        findViewById(R.id.viewError).setVisibility(
                state.getStatus() == UiState.Status.ERROR ? View.VISIBLE : View.GONE);
        if (success) {
            search.submit(state.getData());
        } else if (state.getStatus() == UiState.Status.ERROR) {
            String message = state.getMessage() == null
                    ? getString(R.string.announcement_error_default)
                    : state.getMessage();
            ((TextView) findViewById(R.id.tvErrorMessage)).setText(message);
        }
    }

    private void renderDeleteState(UiState<Boolean> state) {
        if (state == null || state.getStatus() == UiState.Status.LOADING) {
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            Toast.makeText(this, R.string.announcement_delete_success, Toast.LENGTH_SHORT).show();
            loadData();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            Toast.makeText(this, state.getMessage(), Toast.LENGTH_SHORT).show();
        }
        viewModel.consumeDeleteState();
    }

    @Override
    public void onEdit(Announcement announcement) {
        Intent intent = new Intent(this, AnnouncementEditActivity.class);
        intent.putExtra(IntentKeys.EXTRA_ANNOUNCEMENT, announcement);
        editorLauncher.launch(intent);
    }

    @Override
    public void onDelete(Announcement announcement) {
        ConfirmDialog.show(this,
                getString(R.string.announcement_delete_confirm_title),
                getString(R.string.announcement_delete_confirm_message),
                () -> viewModel.deleteAnnouncement(announcement.getId()));
    }
}
