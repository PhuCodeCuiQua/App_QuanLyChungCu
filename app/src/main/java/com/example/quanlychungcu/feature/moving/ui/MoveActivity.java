package com.example.quanlychungcu.feature.moving.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import com.example.quanlychungcu.feature.parking.ui.ParkingViewModel;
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
import com.example.quanlychungcu.feature.moving.data.MoveRepository;
import com.example.quanlychungcu.feature.moving.model.MoveRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class MoveActivity extends AppCompatActivity {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private boolean admin;
    private RadioGroup direction;
    private CheckBox noVehicle;
    private EditText assets, carrier, plate, contact, phone;
    private String apartment;
    private LocalDate day;
    private Integer hour;
    private MoveViewModel model;
    private LinearLayout list;
    private TextView message;
    private MaterialButton send;
    private MaterialButton dateButton;
    private MaterialButton slotButton;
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
        day = state == null ? LocalDate.now(VIETNAM).plusDays(1) : LocalDate.parse(state.getString("date"));
        if (state != null && state.containsKey("hour")) hour = state.getInt("hour");
        setContentView(R.layout.activity_move_requests);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.moveRoot));
        setupViews();
        if (!admin && (apartment == null || apartment.isEmpty())) {
            findViewById(R.id.moveForm).setVisibility(View.GONE);
            findViewById(R.id.btnMoveRefresh).setVisibility(View.GONE);
            message.setText(R.string.move_no_apartment);
            return;
        }
        if (!admin) {
            direction = findViewById(R.id.moveDirection);
            noVehicle = findViewById(R.id.moveNoVehicle);
            assets = findViewById(R.id.etMoveAssets);
            carrier = findViewById(R.id.etMoveCarrier);
            plate = findViewById(R.id.etMovePlate);
            contact = findViewById(R.id.etMoveName);
            phone = findViewById(R.id.etMovePhone);
            noVehicle.setOnCheckedChangeListener((view, checked) -> {
                plate.setEnabled(!checked);
                plate.setError(null);
            });
            findViewById(R.id.btnMoveNew).setOnClickListener(v ->
                    formVisible(findViewById(R.id.moveForm).getVisibility() != View.VISIBLE));
            formVisible(state == null || !state.getBoolean("collapsed"));
        }
        setupModel(app, session.getUid());
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (day == null) return;
        state.putBoolean("collapsed", findViewById(R.id.moveForm).getVisibility() == View.GONE);
        state.putString("date", day.toString());
        if (hour != null) state.putInt("hour", hour);
    }

    private void setupViews() {
        TextView title = findViewById(R.id.tvMoveTitle);
        title.setText(admin ? R.string.move_admin_title : R.string.move_title);
        TextView subtitle = findViewById(R.id.tvMoveSubtitle);
        subtitle.setText(admin ? getString(R.string.move_admin_intro)
                : getString(R.string.move_resident_intro, apartment == null ? "" : apartment));
        list = findViewById(R.id.moveRows);
        message = findViewById(R.id.tvMoveMessage);
        send = findViewById(R.id.btnMoveSend);
        dateButton = findViewById(R.id.btnMoveDate);
        slotButton = findViewById(R.id.btnMoveSlot);
        filter = findViewById(R.id.btnMoveFilter);
        filter.setVisibility(admin ? View.VISIBLE : View.GONE);
        findViewById(R.id.moveForm).setVisibility(admin ? View.GONE : View.VISIBLE);
        findViewById(R.id.btnMoveBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnMoveRefresh).setOnClickListener(view -> model.load());
        dateButton.setOnClickListener(view -> pickDate());
        slotButton.setOnClickListener(view -> pickSlot());
        send.setOnClickListener(view -> send());
        filter.setOnClickListener(view -> {
            model.setOnlyPending(!model.onlyPending());
            showFilter();
        });
        showSelection();
    }

    private void setupModel(AppContainer app, String uid) {
        model = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override public <T extends ViewModel> T create(Class<T> type) {
                return type.cast(new MoveViewModel(new MoveRepository(app.getFirestore()), apartment, uid));
            }
        }).get(MoveViewModel.class);
        showFilter();
        model.rows.observe(this, this::render);
        model.operation.observe(this, this::operationChanged);
        model.load();
    }

    private void showFilter() {
        filter.setText(model.onlyPending() ? R.string.move_show_all : R.string.move_show_pending);
    }

    private void showSelection() {
        dateButton.setText(getString(R.string.move_day, day.format(DAY)));
        slotButton.setText(hour == null ? getString(R.string.move_choose_slot) : range(start(hour)));
    }

    private ZonedDateTime start(int slotHour) { return day.atTime(slotHour, 0).atZone(VIETNAM); }

    private String range(ZonedDateTime start) {
        return getString(R.string.move_slot_range, start.format(TIME), start.plusHours(1).format(TIME));
    }

    private void pickDate() {
        LocalDate today = LocalDate.now(VIETNAM);
        ZoneId deviceZone = ZoneId.systemDefault();
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, date) -> {
            day = LocalDate.of(year, month + 1, date);
            hour = null;
            showSelection();
        }, day.getYear(), day.getMonthValue() - 1, day.getDayOfMonth());
        picker.setTitle(R.string.move_choose_date);
        picker.getDatePicker().setMinDate(today.atStartOfDay(deviceZone).toInstant().toEpochMilli());
        picker.getDatePicker().setMaxDate(today.plusDays(30).atStartOfDay(deviceZone).toInstant().toEpochMilli());
        picker.show();
    }

    private void pickSlot() {
        List<Integer> slots = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        ZonedDateTime now = ZonedDateTime.now(VIETNAM);
        for (int h = 8; h < 18; h++) {
            ZonedDateTime startsAt = start(h);
            if (startsAt.isAfter(now)) {
                slots.add(h);
                labels.add(range(startsAt));
            }
        }
        if (slots.isEmpty()) {
            Toast.makeText(this, R.string.move_no_slots, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.move_choose_slot)
                .setItems(labels.toArray(new String[0]), (dialog, index) -> {
                    hour = slots.get(index);
                    showSelection();
                }).show();
    }

    private void formVisible(boolean visible) {
        findViewById(R.id.moveForm).setVisibility(visible ? View.VISIBLE : View.GONE);
        TextView toggle = findViewById(R.id.btnMoveNew);
        toggle.setVisibility(View.VISIBLE);
        toggle.setText(visible ? R.string.move_history : R.string.move_new);
    }

    private void resetForm() {
        direction.clearCheck();
        noVehicle.setChecked(false);
        for (EditText input : new EditText[]{assets, carrier, plate, contact, phone}) input.setText("");
        hour = null;
        showSelection();
        formVisible(false);
        ((ScrollView) findViewById(R.id.moveRoot)).scrollTo(0, 0);
    }

    private void error(EditText input, int messageId) {
        input.requestFocus();
        input.setError(getString(messageId));
    }

    private void send() {
        int selected = direction.getCheckedRadioButtonId();
        if (selected == View.NO_ID) {
            ((ScrollView) findViewById(R.id.moveRoot)).smoothScrollTo(0, 0);
            Toast.makeText(this, R.string.move_need_direction, Toast.LENGTH_LONG).show();
            return;
        }
        MoveRequest request = new MoveRequest();
        request.direction = selected == R.id.moveIn ? "IN" : "OUT";
        request.assets = assets.getText().toString().trim();
        request.carrier = carrier.getText().toString().trim();
        request.contactName = contact.getText().toString().trim();
        request.contactPhone = MoveRequest.phone(phone.getText().toString());
        request.plate = noVehicle.isChecked() ? "" : ParkingViewModel.normalizePlate(plate.getText().toString());
        if (request.assets.isEmpty()) { error(assets, R.string.move_required); return; }
        if (request.carrier.isEmpty()) { error(carrier, R.string.move_required); return; }
        if (!noVehicle.isChecked() && !ParkingViewModel.validPlate(request.plate)) {
            error(plate, R.string.move_bad_plate);
            return;
        }
        if (request.contactName.isEmpty()) { error(contact, R.string.move_required); return; }
        if (!MoveRequest.validPhone(request.contactPhone)) { error(phone, R.string.move_bad_phone); return; }
        if (hour == null || !start(hour).isAfter(ZonedDateTime.now(VIETNAM))) {
            Toast.makeText(this, R.string.move_choose_future, Toast.LENGTH_LONG).show();
            return;
        }
        request.startAt = Date.from(start(hour).toInstant());
        model.submit(request);
    }

    private void render(UiState<List<MoveRequest>> state) {
        list.removeAllViews();
        message.setVisibility(View.VISIBLE);
        if (state.getStatus() == UiState.Status.SUCCESS) {
            message.setVisibility(View.GONE);
            for (MoveRequest entry : state.getData()) bindRow(entry);
        } else {
            int id = state.getStatus() == UiState.Status.LOADING ? R.string.move_loading
                    : state.getStatus() == UiState.Status.ERROR ? R.string.move_load_error : R.string.move_empty;
            message.setText(id);
        }
    }

    private void bindRow(MoveRequest entry) {
        View row = getLayoutInflater().inflate(R.layout.item_move_request, list, false);
        ZonedDateTime time = entry.startAt.toInstant().atZone(VIETNAM);
        int label = "IN".equals(entry.direction) ? R.string.move_in
                : "OUT".equals(entry.direction) ? R.string.move_out : R.string.move_legacy;
        ((TextView) row.findViewById(R.id.tvMoveDirection)).setText(label);
        if (label != R.string.move_legacy) {
            TextView details = row.findViewById(R.id.tvMoveDetails);
            details.setText(getString(R.string.move_details, entry.assets, entry.carrier,
                    entry.plate == null || entry.plate.isEmpty() ? getString(R.string.move_without_vehicle) : entry.plate,
                    entry.contactName, entry.contactPhone));
            details.setVisibility(View.VISIBLE);
        }
        ((TextView) row.findViewById(R.id.tvMoveRowTitle)).setText(getString(
                R.string.move_booking, entry.apartmentId, time.format(DAY), range(time)));
        int state = MoveRequest.APPROVED.equals(entry.status) ? R.string.move_approved
                : MoveRequest.REJECTED.equals(entry.status) ? R.string.move_rejected : R.string.move_pending;
        ServiceRequestStatus.bind(row.findViewById(R.id.tvMoveRowStatus), state, entry.status);
        TextView reason = row.findViewById(R.id.tvMoveRowReason);
        if (entry.reason != null && !entry.reason.isEmpty()) {
            reason.setVisibility(View.VISIBLE);
            reason.setText(getString(R.string.move_reason_details, entry.reason));
        }
        if (admin && MoveRequest.PENDING.equals(entry.status)) {
            row.findViewById(R.id.moveReview).setVisibility(View.VISIBLE);
            View approve = row.findViewById(R.id.btnMoveApprove);
            approve.setEnabled(time.isAfter(ZonedDateTime.now(VIETNAM)));
            approve.setOnClickListener(view -> {
                if (model.isWorking()) return;
                new MaterialAlertDialogBuilder(this).setTitle(R.string.move_approve)
                        .setMessage(getString(R.string.move_review_confirm, getString(label), entry.apartmentId, time.format(DAY), range(time)))
                        .setNegativeButton(R.string.common_cancel, null)
                        .setPositiveButton(R.string.move_approve,
                                (dialog, which) -> model.review(entry, true, null)).show();
            });
            row.findViewById(R.id.btnMoveReject).setOnClickListener(view -> reject(entry));
        }
        list.addView(row);
    }

    private void reject(MoveRequest entry) {
        if (model.isWorking()) return;
        View content = getLayoutInflater().inflate(R.layout.dialog_move_reject, null);
        TextInputLayout layout = content.findViewById(R.id.tilMoveReason);
        TextInputEditText input = content.findViewById(R.id.etMoveReason);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.move_reject).setView(content)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.move_reject, null).show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                layout.setError(getString(R.string.move_reason_required));
                return;
            }
            dialog.dismiss();
            model.review(entry, false, reason);
        });
    }

    private void operationChanged(UiState<MoveRepository.Outcome> state) {
        if (state == null) return;
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        send.setEnabled(!loading);
        if (loading) return;
        int id = admin ? R.string.move_review_error : R.string.move_submit_error;
        if (state.getStatus() == UiState.Status.SUCCESS) {
            switch (state.getData()) {
                case SAVED:
                    if (!admin) resetForm();
                    id = admin ? R.string.move_review_saved : R.string.move_sent;
                    break;
                case BOOKED: id = R.string.move_slot_booked; break;
                case EXPIRED: id = R.string.move_slot_expired; break;
                case CHANGED: id = R.string.move_changed; break;
            }
        }
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
        model.operation.setValue(null);
    }
}
