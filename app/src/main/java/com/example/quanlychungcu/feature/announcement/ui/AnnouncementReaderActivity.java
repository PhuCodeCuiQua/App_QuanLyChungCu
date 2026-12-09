package com.example.quanlychungcu.feature.announcement.ui;

import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;

abstract class AnnouncementReaderActivity extends AppCompatActivity {
    protected AnnouncementReaderViewModel viewModel;

    protected final void setupReader(int layout, Runnable retry, int emptyMessage) {
        setContentView(layout);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.announcementReaderRoot));
        findViewById(R.id.btnAnnouncementReaderBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(view -> retry.run());
        ((TextView) findViewById(R.id.tvEmptyMessage)).setText(emptyMessage);
        AppContainer container = ChungCuApp.from(this);
        AnnouncementReaderViewModel.Factory factory = new AnnouncementReaderViewModel.Factory(
                container.getAnnouncementRepository(this));
        viewModel = new ViewModelProvider(this, factory).get(AnnouncementReaderViewModel.class);
    }

    protected final boolean hasResidentSession() {
        SessionManager session = ChungCuApp.from(this).getSessionManager();
        if (session.isSignedIn() && session.hasSession()
                && Role.RESIDENT.equals(session.getRole()) && UserStatus.ACTIVE.equals(session.getStatus())) {
            return true;
        }
        finish();
        return false;
    }

    protected final void renderStatus(UiState<?> state, int contentId) {
        UiState.Status status = state.getStatus();
        show(contentId, status == UiState.Status.SUCCESS);
        show(R.id.viewLoading, status == UiState.Status.LOADING);
        show(R.id.viewEmpty, status == UiState.Status.EMPTY);
        show(R.id.viewError, status == UiState.Status.ERROR);
        if (status == UiState.Status.ERROR) {
            ((TextView) findViewById(R.id.tvErrorMessage)).setText(state.getMessage());
        }
    }

    private void show(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
