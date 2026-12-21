package com.example.quanlychungcu.feature.parking.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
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
import com.example.quanlychungcu.feature.parking.data.ParkingRepository;
import com.example.quanlychungcu.feature.parking.model.ParkingRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

public final class ParkingActivity extends AppCompatActivity {
    private static final ZoneId PARKING_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private ParkingViewModel viewModel;
    private boolean admin;
    private String apartmentId;
    private TextInputLayout plateLayout;
    private TextInputEditText plateInput;
    private MaterialButton action;
    private TextView message;
    private LinearLayout rows;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        admin = Role.ADMIN.equals(session.getRole());
        if (!session.isSignedIn() || !session.hasSession() || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))) {
            finish();
            return;
        }
        apartmentId = admin ? null : session.getApartmentId();
        setContentView(R.layout.activity_parking);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.parkingRoot));
        setupViews();
        if (!admin && (apartmentId == null || apartmentId.isEmpty())) {
            message.setText(R.string.parking_no_apartment);
            findViewById(R.id.parkingForm).setVisibility(View.GONE);
            findViewById(R.id.btnParkingRefresh).setVisibility(View.GONE);
            return;
        }
        setupViewModel(app, session.getUid());
    }

    private void setupViews() {
        findViewById(R.id.btnParkingBack).setOnClickListener(view -> finish());
        plateLayout = findViewById(R.id.tilParkingPlate);
        plateInput = findViewById(R.id.etParkingPlate);
        action = findViewById(R.id.btnParkingAction);
        rows = findViewById(R.id.parkingRows);
        message = findViewById(R.id.tvParkingMessage);
        TextView title = findViewById(R.id.tvParkingTitle);
        TextView subtitle = findViewById(R.id.tvParkingSubtitle);
        title.setText(admin ? R.string.parking_admin_title : R.string.parking_resident_title);
        subtitle.setText(admin ? getString(R.string.parking_admin_intro)
                : getString(R.string.parking_apartment, apartmentId == null ? "" : apartmentId));
        findViewById(R.id.rgParkingType).setVisibility(admin ? View.GONE : View.VISIBLE);
        action.setText(admin ? R.string.parking_search : R.string.parking_submit);
        action.setOnClickListener(view -> act());
        MaterialButton refresh = findViewById(R.id.btnParkingRefresh);
        refresh.setText(admin ? R.string.parking_pending_list : R.string.parking_refresh);
        refresh.setOnClickListener(view -> {
            if (admin) {
                plateInput.setText("");
                plateLayout.setError(null);
                viewModel.filter(null);
            } else {
                viewModel.load();
            }
        });
    }

    private void setupViewModel(AppContainer app, String uid) {
        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override public <T extends ViewModel> T create(Class<T> modelClass) {
                return modelClass.cast(new ParkingViewModel(
                        app.getParkingRepository(), apartmentId, uid));
            }
        }).get(ParkingViewModel.class);
        viewModel.rows().observe(this, this::renderRows);
        viewModel.operation().observe(this, this::renderOperation);
        if (viewModel.rows().getValue() == null) viewModel.load();
    }

    private void act() {
        String plate = ParkingViewModel.normalizePlate(plateInput.getText().toString());
        plateLayout.setError(null);
        if (!ParkingViewModel.validPlate(plate)) {
            plateLayout.setError(getString(R.string.parking_invalid_plate));
            return;
        }
        if (admin) {
            viewModel.filter(plate);
        } else {
            RadioGroup types = findViewById(R.id.rgParkingType);
            String type = types.getCheckedRadioButtonId() == R.id.rbParkingCar
                    ? ParkingRequest.CAR : ParkingRequest.MOTORBIKE;
            viewModel.submit(plate, type);
        }
    }

    private void renderRows(UiState<List<ParkingRequest>> state) {
        rows.removeAllViews();
        message.setVisibility(View.VISIBLE);
        switch (state.getStatus()) {
            case LOADING:
                message.setText(R.string.parking_loading);
                return;
            case EMPTY:
                message.setText(R.string.parking_empty);
                return;
            case ERROR:
                message.setText(R.string.parking_load_error);
                return;
            case SUCCESS:
                message.setVisibility(View.GONE);
                for (ParkingRequest entry : state.getData()) showEntry(entry);
                break;
        }
    }

    private void showEntry(ParkingRequest entry) {
        View card = getLayoutInflater().inflate(R.layout.item_parking_request, rows, false);
        ((TextView) card.findViewById(R.id.tvParkingCardPlate)).setText(entry.plate);
        int type = ParkingRequest.CAR.equals(entry.vehicleType) ? R.string.parking_car : R.string.parking_motorbike;
        int status;
        switch (entry.status) {
            case ParkingRequest.APPROVED: status = R.string.parking_approved; break;
            case ParkingRequest.REJECTED: status = R.string.parking_rejected; break;
            case ParkingRequest.END_PENDING: status = entry.replacementPlate == null
                    ? R.string.parking_end_pending : R.string.parking_change_pending; break;
            case ParkingRequest.ENDED: status = R.string.parking_ended; break;
            default: status = R.string.parking_pending; break;
        }
        ((TextView) card.findViewById(R.id.tvParkingCardDetails)).setText(
                getString(R.string.parking_card_details, entry.apartmentId, getString(type)));
        ServiceRequestStatus.bind(card.findViewById(R.id.tvParkingCardStatus), status, entry.status);
        TextView reason = card.findViewById(R.id.tvParkingCardReason);
        if (entry.reason != null && !entry.reason.isEmpty()) {
            reason.setText(getString(R.string.parking_reason_value, entry.reason));
            reason.setVisibility(View.VISIBLE);
        }
        if (admin && ParkingRequest.PENDING.equals(entry.status)) {
            card.findViewById(R.id.parkingReviewActions).setVisibility(View.VISIBLE);
            card.findViewById(R.id.btnParkingApprove).setOnClickListener(view -> review(entry, true));
            card.findViewById(R.id.btnParkingReject).setOnClickListener(view -> review(entry, false));
        }
        if (entry.endedOn != null) {
            String date = entry.endedOn.toInstant().atZone(PARKING_ZONE).toLocalDate()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            reason.setText(getString(R.string.parking_ended_on, date));
            reason.setVisibility(View.VISIBLE);
        } else if (entry.replacementPlate != null) {
            reason.setText(getString(R.string.parking_replacement_plate, entry.replacementPlate));
            reason.setVisibility(View.VISIBLE);
        }
        bindLifecycleActions(card, entry);

        rows.addView(card);
    }

    private void bindLifecycleActions(View card, ParkingRequest entry) {
        MaterialButton first = card.findViewById(R.id.btnParkingReject);
        MaterialButton second = card.findViewById(R.id.btnParkingApprove);
        if (!admin && ParkingRequest.APPROVED.equals(entry.status)) {
            card.findViewById(R.id.parkingReviewActions).setVisibility(View.VISIBLE);
            first.setText(R.string.parking_stop);
            first.setOnClickListener(view -> new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.parking_stop)
                    .setMessage(R.string.parking_end_notice)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.parking_submit,
                            (dialog, which) -> viewModel.requestEnd(entry, null, null))
                    .show());
            second.setText(R.string.parking_change);
            second.setOnClickListener(view -> showReplacementDialog(entry));
        } else if (admin && ParkingRequest.END_PENDING.equals(entry.status)) {
            card.findViewById(R.id.parkingReviewActions).setVisibility(View.VISIBLE);
            first.setVisibility(View.GONE);
            second.setText(R.string.parking_confirm_end);
            second.setOnClickListener(view -> showEndDatePicker(entry));
        } else if (!admin && ParkingRequest.ENDED.equals(entry.status) && entry.replacementPlate != null) {
            card.findViewById(R.id.parkingReviewActions).setVisibility(View.VISIBLE);
            first.setVisibility(View.GONE);
            second.setText(R.string.parking_prepare_replacement);
            second.setOnClickListener(view -> {
                plateInput.setText(entry.replacementPlate);
                plateLayout.setError(null);
                RadioGroup types = findViewById(R.id.rgParkingType);
                types.check(ParkingRequest.CAR.equals(entry.replacementType)
                        ? R.id.rbParkingCar : R.id.rbParkingMotorbike);
                ((ScrollView) findViewById(R.id.parkingRoot)).smoothScrollTo(0, 0);
            });
        }
    }

    private void showReplacementDialog(ParkingRequest entry) {
        View content = getLayoutInflater().inflate(R.layout.dialog_parking_change, null);
        TextInputLayout layout = content.findViewById(R.id.tilParkingPlate);
        TextInputEditText input = content.findViewById(R.id.etParkingPlate);
        RadioGroup types = content.findViewById(R.id.rgParkingType);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.parking_change)
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.parking_submit, null)
                .show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String plate = ParkingViewModel.normalizePlate(input.getText().toString());
            if (!ParkingViewModel.validPlate(plate) || plate.equals(entry.plate)) {
                layout.setError(getString(plate.equals(entry.plate)
                        ? R.string.parking_same_plate : R.string.parking_invalid_plate));
                return;
            }
            String type = types.getCheckedRadioButtonId() == R.id.rbParkingCar
                    ? ParkingRequest.CAR : ParkingRequest.MOTORBIKE;
            dialog.dismiss();
            viewModel.requestEnd(entry, plate, type);
        });
    }

    private void showEndDatePicker(ParkingRequest entry) {
        if (viewModel.isSaving()) return;
        LocalDate today = LocalDate.now(PARKING_ZONE);
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
            LocalDate date = LocalDate.of(year, month + 1, day);
            Date endedOn = Date.from(date.atStartOfDay(PARKING_ZONE).toInstant());
            viewModel.confirmEnd(entry, endedOn);
        }, today.getYear(), today.getMonthValue() - 1, today.getDayOfMonth());
        picker.setTitle(R.string.parking_confirm_end);
        ZoneId deviceZone = ZoneId.systemDefault();
        picker.getDatePicker().setMaxDate(today.atStartOfDay(deviceZone).toInstant().toEpochMilli());
        if (entry.reviewedAt != null) {
            LocalDate firstDay = entry.reviewedAt.toInstant().atZone(PARKING_ZONE).toLocalDate();
            picker.getDatePicker().setMinDate(firstDay.atStartOfDay(deviceZone).toInstant().toEpochMilli());
        }
        picker.show();
    }

    private void review(ParkingRequest entry, boolean approve) {
        if (viewModel.isSaving()) return;
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(approve ? R.string.parking_approve_title : R.string.parking_reject_title)
                .setNegativeButton(android.R.string.cancel, null);
        if (approve) {
            dialog.setMessage(getString(R.string.parking_approve_message, entry.plate, entry.apartmentId))
                    .setPositiveButton(R.string.parking_approve,
                            (window, which) -> viewModel.review(entry, true, null)).show();
            return;
        }
        View content = getLayoutInflater().inflate(R.layout.dialog_parking_reject, null);
        TextInputLayout layout = content.findViewById(R.id.tilParkingReason);
        TextInputEditText input = content.findViewById(R.id.etParkingReason);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)});
        androidx.appcompat.app.AlertDialog window = dialog.setView(content)
                .setPositiveButton(R.string.parking_reject, null).show();
        window.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                layout.setError(getString(R.string.parking_reason_required));
                return;
            }
            window.dismiss();
            viewModel.review(entry, false, value);
        });
    }

    private void renderOperation(UiState<Void> state) {
        action.setEnabled(state.getStatus() != UiState.Status.LOADING);
        if (state.getStatus() == UiState.Status.SUCCESS) {
            if (!admin) plateInput.setText("");
            Toast.makeText(this, admin ? R.string.parking_reviewed : R.string.parking_updated,
                    Toast.LENGTH_SHORT).show();
            viewModel.consumeOperation();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            int messageId = admin ? R.string.parking_save_error : R.string.parking_submit_error;
            if (ParkingRepository.PLATE_IN_USE.equals(state.getMessage())) {
                messageId = R.string.parking_plate_used;
            } else if (ParkingRepository.ALREADY_REVIEWED.equals(state.getMessage())) {
                messageId = R.string.parking_already_reviewed;
            }
            Toast.makeText(this, messageId, Toast.LENGTH_LONG).show();
            viewModel.consumeOperation();
        }
    }
}
