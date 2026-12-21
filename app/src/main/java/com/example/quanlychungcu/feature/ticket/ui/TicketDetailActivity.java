package com.example.quanlychungcu.feature.ticket.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.ui.ServiceRequestStatus;
import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.feature.ticket.model.TicketEvent;
import com.example.quanlychungcu.core.model.TicketCategory;
import com.example.quanlychungcu.core.model.TicketStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public final class TicketDetailActivity extends AppCompatActivity {
    private final ImageLoader imageLoader = new ImageLoader();

    private TicketDetailViewModel viewModel;
    private String ticketId;
    private View loadingView;
    private View errorView;
    private View contentView;
    private View resolutionSection;
    private View imagesSection;
    private TextView errorMessage;
    private TextView title;
    private TextView description;
    private TextView category;
    private TextView status;
    private TextView createdAt;
    private TextView resolution;
    private ImageView[] imageViews;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        setupToolbar();
        if (ticketId == null || ticketId.trim().isEmpty()) {
            Toast.makeText(this, R.string.ticket_error_missing_id, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        observeViewModel();
        loadData();
    }

    private void initViews() {
        setContentView(R.layout.activity_ticket_detail);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.layoutTicketDetailRoot));

        ticketId = getIntent().getStringExtra(IntentKeys.EXTRA_TICKET_ID);
        loadingView = findViewById(R.id.viewLoading);
        errorView = findViewById(R.id.viewError);
        contentView = findViewById(R.id.scrollTicketDetailContent);
        errorMessage = findViewById(R.id.tvErrorMessage);
        title = findViewById(R.id.tvTicketDetailTitle);
        description = findViewById(R.id.tvTicketDetailDescription);
        category = findViewById(R.id.tvTicketDetailCategory);
        status = findViewById(R.id.tvTicketDetailStatus);
        createdAt = findViewById(R.id.tvTicketDetailCreatedAt);
        resolutionSection = findViewById(R.id.layoutTicketDetailResolution);
        resolution = findViewById(R.id.tvTicketDetailResolution);
        imagesSection = findViewById(R.id.layoutTicketDetailImages);
        imageViews = new ImageView[]{
                findViewById(R.id.ivTicketDetailImageOne),
                findViewById(R.id.ivTicketDetailImageTwo),
                findViewById(R.id.ivTicketDetailImageThree)
        };

        SessionManager sessionManager = ChungCuApp.from(this).getSessionManager();
        TicketDetailViewModel.Factory factory = new TicketDetailViewModel.Factory(
                ChungCuApp.from(this).getTicketRepository(),
                sessionManager.getUid(),
                ticketId);
        viewModel = new ViewModelProvider(this, factory).get(TicketDetailViewModel.class);
    }

    private void setupToolbar() {
        findViewById(R.id.btnTicketDetailBack).setOnClickListener(view -> finish());
        TextView screenTitle = findViewById(R.id.tvTicketDetailScreenTitle);
        screenTitle.setText(R.string.ticket_detail_title);
        MaterialButton retryButton = findViewById(R.id.btnRetry);
        retryButton.setOnClickListener(view -> loadData());
    }

    private void observeViewModel() {
        viewModel.getTicket().observe(this, this::renderTicket);
        viewModel.getHistory().observe(this, this::renderHistory);
    }

    private void loadData() {
        viewModel.loadTicket();
    }

    private void renderTicket(UiState<Ticket> state) {
        if (state == null) {
            return;
        }
        boolean success = state.getStatus() == UiState.Status.SUCCESS;
        contentView.setVisibility(success ? View.VISIBLE : View.GONE);
        loadingView.setVisibility(
                state.getStatus() == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        errorView.setVisibility(
                state.getStatus() == UiState.Status.ERROR ? View.VISIBLE : View.GONE);

        if (success && state.getData() != null) {
            bindTicket(state.getData());
        } else if (state.getStatus() == UiState.Status.ERROR) {
            errorMessage.setText(state.getMessage() == null
                    ? getString(R.string.ticket_error_not_found)
                    : state.getMessage());
        }
    }

    private void bindTicket(Ticket ticket) {
        android.view.View rate = findViewById(R.id.btnTicketRating);
        boolean eligible = TicketStatus.RESOLVED.equals(ticket.getStatus())
                && ChungCuApp.from(this).getSessionManager().getUid().equals(ticket.getCreatedBy());
        rate.setVisibility(eligible ? android.view.View.VISIBLE : android.view.View.GONE);
        rate.setOnClickListener(v -> {
            Bundle extras = new Bundle();
            extras.putString(IntentKeys.EXTRA_TICKET_ID, ticketId);
            extras.putString("ticketTitle", ticket.getTitle());
            com.example.quanlychungcu.core.common.Routes.open(this,
                    com.example.quanlychungcu.core.common.Routes.RATINGS, extras);
        });
        title.setText(valueOrUnavailable(ticket.getTitle()));
        description.setText(valueOrUnavailable(ticket.getDescription()));
        category.setText(categoryLabel(ticket.getCategory()));
        ServiceRequestStatus.bind(status, statusLabel(ticket.getStatus()), ticket.getStatus());
        createdAt.setText(ticket.getCreatedAt() == null
                ? getString(R.string.ticket_value_unavailable)
                : new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"))
                        .format(ticket.getCreatedAt()));

        String resolutionText = ticket.getResolution();
        boolean hasResolution = resolutionText != null && !resolutionText.trim().isEmpty();
        resolutionSection.setVisibility(hasResolution ? View.VISIBLE : View.GONE);
        if (hasResolution) {
            resolution.setText(resolutionText);
        }
        bindImages(ticket.getImageUrls());
    }

    private void renderHistory(UiState<List<TicketEvent>> state) {
        TextView history = findViewById(R.id.tvTicketHistory);
        if (state.getStatus() == UiState.Status.LOADING) {
            history.setText(R.string.ticket_history_loading);
        } else if (state.getStatus() == UiState.Status.ERROR) {
            history.setText(R.string.ticket_history_error);
        } else if (state.getStatus() == UiState.Status.EMPTY) {
            history.setText(R.string.ticket_history_empty);
        } else {
            SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"));
            format.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            StringBuilder text = new StringBuilder();
            for (TicketEvent event : state.getData()) {
                if (text.length() > 0) text.append("\n\n");
                if (event.createdAt != null) text.append(format.format(event.createdAt)).append('\n');
                if ("ASSIGNMENT".equals(event.kind) && event.dueAt != null) {
                    text.append(getString(R.string.ticket_assignment_summary, event.assignee,
                            format.format(event.dueAt)));
                } else {
                    text.append(statusLabel(event.status));
                    if (event.resolution != null && !event.resolution.isEmpty()) {
                        text.append('\n').append(event.resolution);
                    }
                }
            }
            history.setText(text);
        }
    }

    private void bindImages(List<String> imageUrls) {
        int imageCount = 0;
        if (imageUrls != null) {
            for (String imageUrl : imageUrls) {
                if (imageUrl == null || imageUrl.trim().isEmpty() || imageCount == imageViews.length) {
                    continue;
                }
                ImageView imageView = imageViews[imageCount++];
                imageView.setVisibility(View.VISIBLE);
                imageLoader.load(imageView, imageUrl);
            }
        }
        for (int index = imageCount; index < imageViews.length; index++) {
            imageViews[index].setImageDrawable(null);
            imageViews[index].setVisibility(View.GONE);
        }
        imagesSection.setVisibility(imageCount == 0 ? View.GONE : View.VISIBLE);
    }

    private String categoryLabel(String value) {
        if (TicketCategory.ELECTRIC.equals(value)) {
            return getString(R.string.ticket_category_electric);
        }
        if (TicketCategory.WATER.equals(value)) {
            return getString(R.string.ticket_category_water);
        }
        if (TicketCategory.ELEVATOR.equals(value)) {
            return getString(R.string.ticket_category_elevator);
        }
        if (TicketCategory.SECURITY.equals(value)) {
            return getString(R.string.ticket_category_security);
        }
        if (TicketCategory.CLEANING.equals(value)) {
            return getString(R.string.ticket_category_cleaning);
        }
        if (TicketCategory.OTHER.equals(value)) {
            return getString(R.string.ticket_category_other);
        }
        return valueOrUnavailable(value);
    }

    private String statusLabel(String value) {
        if (TicketStatus.OPEN.equals(value)) {
            return getString(R.string.ticket_status_open);
        }
        if (TicketStatus.IN_PROGRESS.equals(value)) {
            return getString(R.string.ticket_status_in_progress);
        }
        if (TicketStatus.RESOLVED.equals(value)) {
            return getString(R.string.ticket_status_resolved);
        }
        return valueOrUnavailable(value);
    }


    private String valueOrUnavailable(String value) {
        return value == null || value.isEmpty()
                ? getString(R.string.ticket_value_unavailable)
                : value;
    }
}
