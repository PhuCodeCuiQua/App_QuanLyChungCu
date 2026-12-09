package com.example.quanlychungcu.feature.ticket.ui;

import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.core.model.TicketCategory;
import com.example.quanlychungcu.core.model.TicketStatus;
import com.example.quanlychungcu.feature.ticket.model.TicketStatusTransition;
import com.example.quanlychungcu.core.ui.ConfirmDialog;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public final class TicketAdminDetailActivity extends AppCompatActivity {
    private final ImageLoader imageLoader = new ImageLoader();

    private TicketAdminDetailViewModel viewModel;
    private Ticket ticket;
    private TextView title;
    private TextView description;
    private TextView apartment;
    private TextView category;
    private TextView status;
    private TextView createdAt;
    private TextView resolutionDisplay;
    private View resolutionDisplaySection;
    private View resolutionInputSection;
    private View actionPanel;
    private View imagesSection;
    private TextInputLayout resolutionLayout;
    private TextInputEditText resolutionInput;
    private MaterialButton actionButton;
    private ImageView[] imageViews;
    private boolean isUpdating;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        setupToolbar();
        if (ticket == null || ticket.getId() == null || ticket.getId().trim().isEmpty()) {
            Toast.makeText(this, R.string.ticket_admin_error_missing_ticket, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setupResolutionInput();
        setupActionButton();
        observeViewModel();
    }

    private void initViews() {
        setContentView(R.layout.activity_ticket_admin_detail);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.layoutTicketAdminDetailRoot));

        ticket = getTicketExtra();
        title = findViewById(R.id.tvTicketAdminDetailTitle);
        description = findViewById(R.id.tvTicketAdminDetailDescription);
        apartment = findViewById(R.id.tvTicketAdminDetailApartment);
        category = findViewById(R.id.tvTicketAdminDetailCategory);
        status = findViewById(R.id.tvTicketAdminDetailStatus);
        createdAt = findViewById(R.id.tvTicketAdminDetailCreatedAt);
        resolutionDisplaySection = findViewById(R.id.layoutTicketAdminResolutionDisplay);
        resolutionDisplay = findViewById(R.id.tvTicketAdminResolutionDisplay);
        resolutionInputSection = findViewById(R.id.layoutTicketAdminResolutionInput);
        actionPanel = findViewById(R.id.layoutTicketAdminActionPanel);
        resolutionLayout = findViewById(R.id.tilTicketAdminResolution);
        resolutionInput = findViewById(R.id.etInput);
        actionButton = findViewById(R.id.btnTicketAdminAction);
        imagesSection = findViewById(R.id.layoutTicketAdminImages);
        imageViews = new ImageView[]{
                findViewById(R.id.ivTicketAdminImageOne),
                findViewById(R.id.ivTicketAdminImageTwo),
                findViewById(R.id.ivTicketAdminImageThree)
        };

        if (ticket != null) {
            TicketAdminDetailViewModel.Factory factory = new TicketAdminDetailViewModel.Factory(
                    ChungCuApp.from(this).getTicketRepository(), ticket);
            viewModel = new ViewModelProvider(this, factory).get(TicketAdminDetailViewModel.class);
        }
    }

    private void setupToolbar() {
        findViewById(R.id.btnTicketAdminDetailBack).setOnClickListener(view -> finish());
        TextView screenTitle = findViewById(R.id.tvTicketAdminDetailScreenTitle);
        screenTitle.setText(R.string.ticket_admin_detail_title);
    }

    private void setupResolutionInput() {
        resolutionLayout.setHint(R.string.ticket_label_resolution);
        resolutionInput.setHint(R.string.ticket_hint_resolution);
        resolutionInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        resolutionInput.setMinLines(4);
        resolutionInput.setGravity(Gravity.TOP);
        resolutionInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                resolutionLayout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
    }

    private void setupActionButton() {
        actionButton.setOnClickListener(view -> confirmNextAction());
    }

    private void observeViewModel() {
        viewModel.getTicketState().observe(this, this::renderTicket);
        viewModel.getActionState().observe(this, this::renderActionState);
    }

    private void renderTicket(UiState<Ticket> state) {
        if (state == null || state.getStatus() != UiState.Status.SUCCESS || state.getData() == null) {
            return;
        }
        ticket = state.getData();
        title.setText(valueOrUnavailable(ticket.getTitle()));
        description.setText(valueOrUnavailable(ticket.getDescription()));
        apartment.setText(valueOrUnavailable(ticket.getApartmentId()));
        category.setText(categoryLabel(ticket.getCategory()));
        status.setText(statusLabel(ticket.getStatus()));
        status.setTextColor(getColor(statusColor(ticket.getStatus())));
        createdAt.setText(ticket.getCreatedAt() == null
                ? getString(R.string.ticket_value_unavailable)
                : new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"))
                        .format(ticket.getCreatedAt()));

        String resolution = ticket.getResolution();
        boolean hasResolution = resolution != null && !resolution.trim().isEmpty();
        resolutionDisplaySection.setVisibility(hasResolution ? View.VISIBLE : View.GONE);
        if (hasResolution) {
            resolutionDisplay.setText(resolution);
        }
        if (TicketStatus.IN_PROGRESS.equals(ticket.getStatus())
                && valueOf(resolutionInput).isEmpty() && hasResolution) {
            resolutionInput.setText(resolution);
        }
        bindImages(ticket.getImageUrls());
        renderActionsForStatus();
    }

    private void renderActionState(UiState<String> state) {
        if (state == null) {
            return;
        }
        if (state.getStatus() == UiState.Status.LOADING) {
            isUpdating = true;
            actionButton.setEnabled(false);
            actionButton.setText(R.string.ticket_admin_updating);
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            isUpdating = false;
            renderActionsForStatus();
            setResult(RESULT_OK);
            Toast.makeText(this, TicketStatus.IN_PROGRESS.equals(state.getData())
                    ? R.string.ticket_admin_accept_success
                    : R.string.ticket_admin_resolve_success, Toast.LENGTH_SHORT).show();
            viewModel.consumeActionState();
            return;
        }
        if (state.getStatus() == UiState.Status.ERROR) {
            isUpdating = false;
            actionButton.setEnabled(true);
            setResult(RESULT_OK);
            renderActionsForStatus();
            String message = state.getMessage() == null
                    ? getString(R.string.ticket_error_status_changed)
                    : state.getMessage() + "\n" + getString(R.string.ticket_error_status_changed);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            viewModel.consumeActionState();
        }
    }

    private void confirmNextAction() {
        if (isUpdating) {
            return;
        }
        String nextStatus = TicketStatusTransition.nextStatus(ticket.getStatus());
        if (nextStatus == null) {
            return;
        }
        if (TicketStatusTransition.isResolutionRequired(nextStatus)) {
            String resolution = valueOf(resolutionInput);
            if (!TicketStatusTransition.isValidUpdate(
                    ticket.getStatus(), nextStatus, resolution)) {
                resolutionLayout.setError(getString(R.string.ticket_error_resolution_required));
                return;
            }
            ConfirmDialog.show(this,
                    getString(R.string.ticket_confirm_resolve_title),
                    getString(R.string.ticket_confirm_resolve_message),
                    () -> viewModel.advanceStatus(resolution));
        } else {
            ConfirmDialog.show(this,
                    getString(R.string.ticket_confirm_accept_title),
                    getString(R.string.ticket_confirm_accept_message),
                    () -> viewModel.advanceStatus(ticket.getResolution()));
        }
    }

    private void renderActionsForStatus() {
        String nextStatus = TicketStatusTransition.nextStatus(ticket.getStatus());
        boolean canAdvance = nextStatus != null;
        boolean resolutionRequired = TicketStatusTransition.isResolutionRequired(nextStatus);
        resolutionInputSection.setVisibility(resolutionRequired ? View.VISIBLE : View.GONE);
        actionPanel.setVisibility(canAdvance ? View.VISIBLE : View.GONE);
        actionButton.setEnabled(canAdvance && !isUpdating);
        if (canAdvance && !isUpdating) {
            actionButton.setText(resolutionRequired
                    ? R.string.ticket_button_resolve
                    : R.string.ticket_button_accept);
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

    private int statusColor(String value) {
        if (TicketStatus.OPEN.equals(value)) {
            return R.color.status_open;
        }
        if (TicketStatus.IN_PROGRESS.equals(value)) {
            return R.color.status_in_progress;
        }
        if (TicketStatus.RESOLVED.equals(value)) {
            return R.color.status_resolved;
        }
        return R.color.on_surface;
    }

    private String valueOrUnavailable(String value) {
        return value == null || value.isEmpty()
                ? getString(R.string.ticket_value_unavailable)
                : value;
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private Ticket getTicketExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(IntentKeys.EXTRA_TICKET, Ticket.class);
        }
        Object value = getIntent().getSerializableExtra(IntentKeys.EXTRA_TICKET);
        return value instanceof Ticket ? (Ticket) value : null;
    }
}
