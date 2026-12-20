package com.example.quanlychungcu.feature.cards.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.core.ui.ServiceRequestStatus;
import com.example.quanlychungcu.feature.cards.data.CardRequestRepository;
import com.example.quanlychungcu.feature.cards.model.CardRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

public final class CardRequestActivity extends AppCompatActivity {
    private boolean admin;
    private String apartment;
    private String type = CardRequest.NEW;
    private CardRequestViewModel model;
    private LinearLayout list;
    private TextView message;
    private MaterialButton send;
    private TextInputLayout reasonLayout;
    private MaterialButton typeButton;
    private MaterialButton filter;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        admin = Role.ADMIN.equals(session.getRole());
        if (!session.hasSession() || !session.isSignedIn() || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))) {
            finish();
            return;
        }
        apartment = admin ? null : session.getApartmentId();
        if (state != null) type = state.getString("type", CardRequest.NEW);
        setContentView(R.layout.activity_card_requests);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.cardRoot));
        setupViews();
        if (!admin && (apartment == null || apartment.isEmpty())) {
            findViewById(R.id.cardForm).setVisibility(View.GONE);
            findViewById(R.id.btnCardRefresh).setVisibility(View.GONE);
            message.setText(R.string.card_no_apartment);
            return;
        }
        setupModel(app, session.getUid(), session.getDisplayName());
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("type", type);
    }

    private void setupViews() {
        TextView title = findViewById(R.id.tvCardTitle);
        title.setText(admin ? R.string.card_admin_title : R.string.card_title);
        TextView subtitle = findViewById(R.id.tvCardSubtitle);
        subtitle.setText(admin ? getString(R.string.card_admin_intro)
                : getString(R.string.card_resident_intro, apartment == null ? "" : apartment));
        list = findViewById(R.id.cardRows);
        message = findViewById(R.id.tvCardMessage);
        send = findViewById(R.id.btnCardSend);
        reasonLayout = findViewById(R.id.tilCardReplacementReason);
        typeButton = findViewById(R.id.btnCardType);
        filter = findViewById(R.id.btnCardFilter);
        filter.setVisibility(admin ? View.VISIBLE : View.GONE);
        findViewById(R.id.cardForm).setVisibility(admin ? View.GONE : View.VISIBLE);
        findViewById(R.id.btnCardBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnCardRefresh).setOnClickListener(view -> model.load());
        typeButton.setOnClickListener(view -> pickType());
        send.setOnClickListener(view -> send());
        filter.setOnClickListener(view -> {
            model.setOnlyPending(!model.onlyPending());
            showFilter();
        });
        showSelection();
    }

    private void setupModel(AppContainer app, String uid, String residentName) {
        model = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override public <T extends ViewModel> T create(Class<T> type) {
                return type.cast(new CardRequestViewModel(new CardRequestRepository(app.getFirestore()), apartment, uid, residentName));
            }
        }).get(CardRequestViewModel.class);
        showFilter();
        model.rows.observe(this, this::render);
        model.operation.observe(this, this::operationChanged);
        model.load();
    }

    private void showFilter() {
        filter.setText(model.onlyPending() ? R.string.card_show_all : R.string.card_show_pending);
    }

    private void showSelection() {
        typeButton.setText(CardRequest.REPLACEMENT.equals(type) ? R.string.card_replacement : R.string.card_new);
        reasonLayout.setVisibility(CardRequest.REPLACEMENT.equals(type) ? View.VISIBLE : View.GONE);
    }

    private void pickType() {
        String[] types = {getString(R.string.card_new), getString(R.string.card_replacement)};
        new MaterialAlertDialogBuilder(this).setTitle(R.string.card_choose_type)
                .setItems(types, (dialog, index) -> {
                    type = index == 0 ? CardRequest.NEW : CardRequest.REPLACEMENT;
                    reasonLayout.setError(null);
                    showSelection();
                }).show();
    }

    private void send() {
        TextInputEditText note = findViewById(R.id.etCardReplacementReason);
        String reason = note.getText().toString().trim();
        if (CardRequest.REPLACEMENT.equals(type) && reason.isEmpty()) {
            reasonLayout.setError(getString(R.string.card_replacement_required));
            return;
        }
        reasonLayout.setError(null);
        model.submit(type, CardRequest.REPLACEMENT.equals(type) ? reason : null);
    }

    private void render(UiState<List<CardRequest>> state) {
        list.removeAllViews();
        message.setVisibility(View.VISIBLE);
        if (state.getStatus() == UiState.Status.SUCCESS) {
            message.setVisibility(View.GONE);
            for (CardRequest entry : state.getData()) bindRow(entry);
        } else {
            int id = state.getStatus() == UiState.Status.LOADING ? R.string.card_loading
                    : state.getStatus() == UiState.Status.ERROR ? R.string.card_load_error : R.string.card_empty;
            message.setText(id);
        }
    }

    private void bindRow(CardRequest entry) {
        View row = getLayoutInflater().inflate(R.layout.item_card_request, list, false);
        String typeLabel = getString(CardRequest.REPLACEMENT.equals(entry.type)
                ? R.string.card_replacement : R.string.card_new);
        ((TextView) row.findViewById(R.id.tvCardRowTitle)).setText(getString(
                R.string.card_request_title, entry.apartmentId, typeLabel));
        TextView details = row.findViewById(R.id.tvCardRowDetails);
        String resident = entry.residentName == null ? "" : entry.residentName;
        String submitted = entry.createdAt == null ? ""
                : java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM,
                        new java.util.Locale("vi", "VN")).format(entry.createdAt);
        details.setText(getString(R.string.card_submitted_by, resident, submitted));
        TextView replacementReason = row.findViewById(R.id.tvCardRowReplacementReason);
        if (entry.replacementReason != null && !entry.replacementReason.isEmpty()) {
            replacementReason.setVisibility(View.VISIBLE);
            replacementReason.setText(getString(R.string.card_replacement_details, entry.replacementReason));
        }

        int state = CardRequest.APPROVED.equals(entry.status) ? R.string.card_approved
                : CardRequest.REJECTED.equals(entry.status) ? R.string.card_rejected : R.string.card_pending;
        ServiceRequestStatus.bind(row.findViewById(R.id.tvCardRowStatus), state, entry.status);
        TextView reason = row.findViewById(R.id.tvCardRowReason);
        if (entry.reason != null && !entry.reason.isEmpty()) {
            reason.setVisibility(View.VISIBLE);
            reason.setText(getString(R.string.card_reason_details, entry.reason));
        }
        if (admin && CardRequest.PENDING.equals(entry.status)) {
            row.findViewById(R.id.cardReview).setVisibility(View.VISIBLE);
            View approve = row.findViewById(R.id.btnCardApprove);
            approve.setOnClickListener(view -> {
                if (model.isWorking()) return;
                new MaterialAlertDialogBuilder(this).setTitle(R.string.card_approve)
                        .setMessage(getString(R.string.card_approve_message, entry.apartmentId, typeLabel))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.card_approve,
                                (dialog, which) -> model.review(entry, true, null)).show();
            });
            row.findViewById(R.id.btnCardReject).setOnClickListener(view -> reject(entry));
        }
        list.addView(row);
    }

    private void reject(CardRequest entry) {
        if (model.isWorking()) return;
        View content = getLayoutInflater().inflate(R.layout.dialog_card_reject, null);
        TextInputLayout layout = content.findViewById(R.id.tilCardReason);
        TextInputEditText input = content.findViewById(R.id.etCardReason);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.card_reject).setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.card_reject, null).show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                layout.setError(getString(R.string.card_reason_required));
                return;
            }
            dialog.dismiss();
            model.review(entry, false, reason);
        });
    }

    private void operationChanged(UiState<CardRequestRepository.Outcome> state) {
        if (state == null) return;
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        send.setEnabled(!loading);
        if (loading) return;
        int id = admin ? R.string.card_review_error : R.string.card_submit_error;
        if (state.getStatus() == UiState.Status.SUCCESS) {
            switch (state.getData()) {
                case SAVED: id = admin ? R.string.card_review_saved : R.string.card_sent; break;
                case CHANGED: id = R.string.card_changed; break;
            }
        }
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
        model.operation.setValue(null);
    }
}
