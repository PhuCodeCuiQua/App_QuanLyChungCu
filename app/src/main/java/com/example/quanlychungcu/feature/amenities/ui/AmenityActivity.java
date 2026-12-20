package com.example.quanlychungcu.feature.amenities.ui;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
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
import com.example.quanlychungcu.feature.amenities.data.AmenityRepository;
import com.example.quanlychungcu.feature.amenities.model.AmenityRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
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

public final class AmenityActivity extends AppCompatActivity {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private boolean admin;
    private String apartment;
    private LocalDate day;
    private Integer hour;
    private AmenityViewModel model;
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
        setContentView(R.layout.activity_amenity_requests);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.amenityRoot));
        setupViews();
        if (!admin && (apartment == null || apartment.isEmpty())) {
            findViewById(R.id.amenityForm).setVisibility(View.GONE);
            findViewById(R.id.btnAmenityRefresh).setVisibility(View.GONE);
            message.setText(R.string.amenity_no_apartment);
            return;
        }
        setupModel(app, session.getUid());
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("date", day.toString());
        if (hour != null) state.putInt("hour", hour);
    }

    private void setupViews() {
        TextView title = findViewById(R.id.tvAmenityTitle);
        title.setText(admin ? R.string.amenity_admin_title : R.string.amenity_title);
        TextView subtitle = findViewById(R.id.tvAmenitySubtitle);
        subtitle.setText(admin ? getString(R.string.amenity_admin_intro)
                : getString(R.string.amenity_resident_intro));
        list = findViewById(R.id.amenityRows);
        message = findViewById(R.id.tvAmenityMessage);
        send = findViewById(R.id.btnAmenitySend);
        dateButton = findViewById(R.id.btnAmenityDate);
        slotButton = findViewById(R.id.btnAmenitySlot);
        findViewById(R.id.amenityWalkIn).setVisibility(admin ? View.GONE : View.VISIBLE);
        TextView listTitle = findViewById(R.id.tvAmenityListTitle);
        listTitle.setText(admin ? R.string.amenity_review_queue : R.string.amenity_history);
        filter = findViewById(R.id.btnAmenityFilter);
        filter.setVisibility(admin ? View.VISIBLE : View.GONE);
        findViewById(R.id.amenityForm).setVisibility(admin ? View.GONE : View.VISIBLE);
        findViewById(R.id.btnAmenityBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnAmenityRefresh).setOnClickListener(view -> model.load());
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
                return type.cast(new AmenityViewModel(new AmenityRepository(app.getFirestore()), apartment, uid));
            }
        }).get(AmenityViewModel.class);
        showFilter();
        model.rows.observe(this, this::render);
        model.operation.observe(this, this::operationChanged);
        model.load();
    }

    private void showFilter() {
        filter.setText(model.onlyPending() ? R.string.amenity_show_all : R.string.amenity_show_pending);
    }

    private int amenityLabel(String key) {
        if ("POOL".equals(key)) return R.string.amenity_pool;
        if (AmenityRequest.COMMUNITY.equals(key)) return R.string.amenity_community;
        return R.string.amenity_gym;
    }

    private void showSelection() {
        dateButton.setText(getString(R.string.amenity_day, day.format(DAY)));
        slotButton.setText(hour == null ? getString(R.string.amenity_choose_slot) : range(start(hour)));
    }

    private ZonedDateTime start(int slotHour) { return day.atTime(slotHour, 0).atZone(VIETNAM); }

    private String range(ZonedDateTime start) {
        return getString(R.string.amenity_slot_range, start.format(TIME), start.plusHours(1).format(TIME));
    }

    private void pickDate() {
        LocalDate today = LocalDate.now(VIETNAM);
        ZoneId deviceZone = ZoneId.systemDefault();
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, date) -> {
            day = LocalDate.of(year, month + 1, date);
            hour = null;
            showSelection();
        }, day.getYear(), day.getMonthValue() - 1, day.getDayOfMonth());
        picker.setTitle(R.string.amenity_choose_date);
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
            Toast.makeText(this, R.string.amenity_no_slots, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.amenity_choose_slot)
                .setItems(labels.toArray(new String[0]), (dialog, index) -> {
                    hour = slots.get(index);
                    showSelection();
                }).show();
    }

    private void send() {
        if (hour == null || !start(hour).isAfter(ZonedDateTime.now(VIETNAM))) {
            Toast.makeText(this, R.string.amenity_choose_future, Toast.LENGTH_LONG).show();
            return;
        }
        model.submit(AmenityRequest.COMMUNITY, Date.from(start(hour).toInstant()));
    }

    private void render(UiState<List<AmenityRequest>> state) {
        list.removeAllViews();
        message.setVisibility(View.VISIBLE);
        if (state.getStatus() == UiState.Status.SUCCESS) {
            message.setVisibility(View.GONE);
            for (AmenityRequest entry : state.getData()) bindRow(entry);
        } else {
            int id = state.getStatus() == UiState.Status.LOADING ? R.string.amenity_loading
                    : state.getStatus() == UiState.Status.ERROR ? R.string.amenity_load_error : R.string.amenity_empty;
            message.setText(id);
        }
    }

    private void bindRow(AmenityRequest entry) {
        View row = getLayoutInflater().inflate(R.layout.item_amenity_request, list, false);
        ZonedDateTime time = entry.startAt.toInstant().atZone(VIETNAM);
        ((TextView) row.findViewById(R.id.tvAmenityRowTitle)).setText(getString(
                R.string.amenity_booking, entry.apartmentId, getString(amenityLabel(entry.amenity)), time.format(DAY), range(time)));
        int state = AmenityRequest.APPROVED.equals(entry.status) ? R.string.amenity_approved
                : AmenityRequest.REJECTED.equals(entry.status) ? R.string.amenity_rejected : R.string.amenity_pending;
        boolean pending = AmenityRequest.PENDING.equals(entry.status);
        boolean bookable = AmenityRequest.COMMUNITY.equals(entry.amenity);
        TextView status = row.findViewById(R.id.tvAmenityRowStatus);
        status.setText(pending && !bookable ? R.string.amenity_walk_in_status : state);
        int background = ContextCompat.getColor(this, R.color.amenity_pending_surface);
        int foreground = ContextCompat.getColor(this, R.color.amenity_pending_ink);
        if (state == R.string.amenity_approved || (pending && !bookable)) {
            background = ContextCompat.getColor(this, R.color.amenity_gym_surface);
            foreground = ContextCompat.getColor(this, R.color.amenity_gym_ink);
        } else if (state == R.string.amenity_rejected) {
            background = MaterialColors.getColor(status, com.google.android.material.R.attr.colorErrorContainer);
            foreground = MaterialColors.getColor(status, com.google.android.material.R.attr.colorOnErrorContainer);
        }
        status.setBackgroundTintList(ColorStateList.valueOf(background));
        status.setTextColor(foreground);
        TextView reason = row.findViewById(R.id.tvAmenityRowReason);
        if (entry.reason != null && !entry.reason.isEmpty()) {
            reason.setVisibility(View.VISIBLE);
            reason.setText(getString(R.string.amenity_reason_details, entry.reason));
        }
        if (admin && AmenityRequest.PENDING.equals(entry.status)) {
            row.findViewById(R.id.amenityReview).setVisibility(View.VISIBLE);
            View approve = row.findViewById(R.id.btnAmenityApprove);
            approve.setVisibility(bookable ? View.VISIBLE : View.GONE);
            approve.setEnabled(time.isAfter(ZonedDateTime.now(VIETNAM)));
            approve.setOnClickListener(view -> {
                if (model.isWorking()) return;
                new MaterialAlertDialogBuilder(this).setTitle(R.string.amenity_approve)
                        .setMessage(getString(R.string.amenity_approve_message, entry.apartmentId, getString(amenityLabel(entry.amenity)), range(time)))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.amenity_approve,
                                (dialog, which) -> model.review(entry, true, null)).show();
            });
            row.findViewById(R.id.btnAmenityReject).setOnClickListener(view -> reject(entry));
        }
        list.addView(row);
    }

    private void reject(AmenityRequest entry) {
        if (model.isWorking()) return;
        View content = getLayoutInflater().inflate(R.layout.dialog_amenity_reject, null);
        TextInputLayout layout = content.findViewById(R.id.tilAmenityReason);
        TextInputEditText input = content.findViewById(R.id.etAmenityReason);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.amenity_reject).setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.amenity_reject, null).show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                layout.setError(getString(R.string.amenity_reason_required));
                return;
            }
            dialog.dismiss();
            model.review(entry, false, reason);
        });
    }

    private void operationChanged(UiState<AmenityRepository.Outcome> state) {
        if (state == null) return;
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        send.setEnabled(!loading);
        if (loading) return;
        int id = admin ? R.string.amenity_review_error : R.string.amenity_submit_error;
        if (state.getStatus() == UiState.Status.SUCCESS) {
            switch (state.getData()) {
                case SAVED: id = admin ? R.string.amenity_review_saved : R.string.amenity_sent; break;
                case BOOKED: id = R.string.amenity_slot_booked; break;
                case EXPIRED: id = R.string.amenity_slot_expired; break;
                case CHANGED: id = R.string.amenity_changed; break;
            }
        }
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
        model.operation.setValue(null);
    }
}
