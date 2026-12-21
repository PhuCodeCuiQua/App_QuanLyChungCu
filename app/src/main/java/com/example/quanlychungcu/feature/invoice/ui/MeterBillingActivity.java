package com.example.quanlychungcu.feature.invoice.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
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
import com.example.quanlychungcu.feature.invoice.data.MeterBillingRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MeterBillingActivity extends AppCompatActivity {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int[] SETTINGS = {R.id.etMeterPeriod, R.id.etMeterElectricRate,
            R.id.etMeterWaterRate, R.id.etMeterService, R.id.etMeterParking};
    private static final int[] READINGS = {R.id.etMeterElectricStart, R.id.etMeterElectricEnd,
            R.id.etMeterWaterStart, R.id.etMeterWaterEnd};
    private final List<MeterBillingRepository.Row> eligible = new ArrayList<>();
    private MeterBillingViewModel model;
    private LocalDate due;
    private LinearLayout list;
    private TextView summary;
    private MaterialButton issue;
    private boolean validPreview;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        if (!session.isSignedIn() || !session.hasSession() || !Role.ADMIN.equals(session.getRole())
                || !UserStatus.ACTIVE.equals(session.getStatus())) {
            finish();
            return;
        }
        setContentView(R.layout.activity_meter_billing);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.meterBillingRoot));
        due = state == null ? LocalDate.now(VIETNAM).plusDays(7) : LocalDate.parse(state.getString("due"));
        if (state == null) input(SETTINGS[0]).setText(YearMonth.now(VIETNAM).toString());
        setup(app);
    }

    private void setup(AppContainer app) {
        model = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override public <T extends ViewModel> T create(Class<T> type) {
                return type.cast(new MeterBillingViewModel(
                        new MeterBillingRepository(app.getFirestore(), app.getInvoiceRepository())));
            }
        }).get(MeterBillingViewModel.class);
        list = findViewById(R.id.meterRows);
        summary = findViewById(R.id.tvMeterSummary);
        issue = findViewById(R.id.btnMeterIssue);
        findViewById(R.id.btnMeterBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnMeterDue).setOnClickListener(view -> chooseDue());
        findViewById(R.id.btnMeterPreview).setOnClickListener(view -> preview());
        issue.setOnClickListener(view -> confirmIssue());
        for (int id : SETTINGS) input(id).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                invalidatePreview();
            }
            @Override public void afterTextChanged(Editable value) {}
        });
        showDue();
        model.rows.observe(this, this::render);
        model.busy.observe(this, value -> {
            boolean busy = Boolean.TRUE.equals(value);
            for (int id : SETTINGS) input(id).setEnabled(!busy);
            findViewById(R.id.btnMeterDue).setEnabled(!busy);
            findViewById(R.id.btnMeterPreview).setEnabled(!busy);
            list.setAlpha(busy ? 0.65f : 1f);
            issue.setEnabled(!busy && validPreview && !eligible.isEmpty());
        });
        model.report.observe(this, report -> {
            if (report == null) return;
            new MaterialAlertDialogBuilder(this)
                    .setMessage(getString(R.string.meter_result, report.created, report.duplicates, report.failed))
                    .setPositiveButton(android.R.string.ok, null).show();
            model.report.setValue(null);
        });
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("due", due.toString());
    }

    private EditText input(int id) { return findViewById(id); }

    private void chooseDue() {
        new DatePickerDialog(this, (view, year, month, day) -> {
            due = LocalDate.of(year, month + 1, day);
            showDue();
            invalidatePreview();
        }, due.getYear(), due.getMonthValue() - 1, due.getDayOfMonth()).show();
    }

    private void showDue() {
        ((MaterialButton) findViewById(R.id.btnMeterDue)).setText(getString(R.string.meter_due, due));
    }

    private void invalidatePreview() {
        validPreview = false;
        list.removeAllViews();
        summary.setText(R.string.meter_preview_required);
        issue.setEnabled(false);
    }

    private long number(EditText field, long maximum, boolean optional) {
        String value = field.getText().toString().trim();
        if (optional && value.isEmpty()) return 0;
        try {
            long parsed = Long.parseLong(value);
            if (parsed >= 0 && parsed <= maximum) return parsed;
        } catch (NumberFormatException ignored) {
            // The common validation message below also covers missing or overflowing values.
        }
        field.setError(getString(R.string.meter_number_error, maximum));
        return -1;
    }

    private void preview() {
        String period = input(SETTINGS[0]).getText().toString().trim();
        if (!period.matches("[0-9]{4}-(0[1-9]|1[0-2])")) {
            input(SETTINGS[0]).setError(getString(R.string.meter_period_error));
            return;
        }
        long electric = number(input(SETTINGS[1]), 100_000_000L, false);
        long water = number(input(SETTINGS[2]), 100_000_000L, false);
        long service = number(input(SETTINGS[3]), 100_000_000L, true);
        long parking = number(input(SETTINGS[4]), 100_000_000L, true);
        if (electric < 0 || water < 0 || service < 0 || parking < 0) return;
        Date deadline = Date.from(due.plusDays(1).atStartOfDay(VIETNAM).toInstant().minusMillis(1));
        model.preview(new MeterBillingViewModel.Settings(period, electric, water, service, parking, deadline));
    }

    private void render(UiState<List<MeterBillingRepository.Row>> state) {
        list.removeAllViews();
        eligible.clear();
        validPreview = state.getStatus() == UiState.Status.SUCCESS;
        issue.setEnabled(false);
        if (!validPreview) {
            summary.setText(state.getStatus() == UiState.Status.LOADING
                    ? R.string.meter_loading : R.string.meter_load_error);
            return;
        }
        int missing = 0, duplicates = 0, invalid = 0;
        long total = 0;
        for (MeterBillingRepository.Row row : state.getData()) {
            View card = getLayoutInflater().inflate(R.layout.item_meter_billing, list, false);
            ((TextView) card.findViewById(R.id.tvMeterApartment)).setText(row.apartment);
            TextView detail = card.findViewById(R.id.tvMeterRowState);
            View edit = card.findViewById(R.id.btnMeterEdit);
            edit.setVisibility(row.duplicate ? View.GONE : View.VISIBLE);
            edit.setOnClickListener(view -> editReading(row));
            if (row.duplicate) {
                duplicates++;
                detail.setText(R.string.meter_duplicate);
            } else if (row.reading == null) {
                missing++;
                detail.setText(R.string.meter_missing);
            } else if (row.invoice == null) {
                invalid++;
                detail.setText(R.string.meter_invalid_amount);
            } else {
                eligible.add(row);
                total += row.invoice.getTotalVnd();
                detail.setText(getString(R.string.meter_amounts, money(row.invoice.getElectricityVnd()),
                        money(row.invoice.getWaterVnd()), money(row.invoice.getServiceVnd()),
                        money(row.invoice.getParkingVnd()), money(row.invoice.getTotalVnd())));
            }
            list.addView(card);
        }
        summary.setText(getString(R.string.meter_preview_summary, eligible.size(), missing,
                duplicates, invalid, money(total)));
        issue.setEnabled(!eligible.isEmpty() && !Boolean.TRUE.equals(model.busy.getValue()));
    }

    private String money(long amount) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(amount);
    }

    private void editReading(MeterBillingRepository.Row row) {
        if (Boolean.TRUE.equals(model.busy.getValue()) || !validPreview) return;
        View content = getLayoutInflater().inflate(R.layout.dialog_meter_readings, null);
        EditText[] fields = new EditText[READINGS.length];
        for (int i = 0; i < fields.length; i++) fields[i] = content.findViewById(READINGS[i]);
        if (row.reading != null) {
            long[] values = {row.reading.electricityStart, row.reading.electricityEnd,
                    row.reading.waterStart, row.reading.waterEnd};
            for (int i = 0; i < fields.length; i++) fields[i].setText(String.valueOf(values[i]));
        }
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.meter_edit_title, row.apartment)).setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.meter_save, null).show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            long[] values = new long[fields.length];
            for (int i = 0; i < fields.length; i++) {
                values[i] = number(fields[i], 1_000_000_000L, false);
                if (values[i] < 0) return;
            }
            if (values[1] < values[0] || values[3] < values[2]) {
                fields[values[1] < values[0] ? 1 : 3].setError(getString(R.string.meter_decreasing));
                return;
            }
            dialog.dismiss();
            model.save(row.apartment, new MeterBillingRepository.Reading(values[0], values[1], values[2], values[3]));
        });
    }

    private void confirmIssue() {
        if (!validPreview || eligible.isEmpty()) return;
        List<MeterBillingRepository.Row> selected = new ArrayList<>(eligible);
        new MaterialAlertDialogBuilder(this).setTitle(R.string.meter_issue)
                .setMessage(getString(R.string.meter_issue_message, selected.size()))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.meter_issue, (dialog, which) -> model.issue(selected)).show();
    }
}
