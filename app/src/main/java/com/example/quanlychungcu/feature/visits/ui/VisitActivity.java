package com.example.quanlychungcu.feature.visits.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.visits.model.Visit;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;

public final class VisitActivity extends AppCompatActivity {
    private VisitViewModel model;
    private boolean admin;
    private LinearLayout list;
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy").withZone(VN);
    private final ActivityResultLauncher<ScanOptions> scan =
            registerForActivityResult(
                    new ScanContract(),
                    result -> {
                        if (result.getContents() != null) lookupVisit(result.getContents());
                    });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        admin = Role.ADMIN.equals(session.getRole());
        if (!session.hasSession()
                || !session.isSignedIn()
                || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))) {
            finish();
            return;
        }
        initViews();
        if (!admin && (session.getApartmentId() == null || session.getApartmentId().isEmpty())) {
            addLabel(list, getString(R.string.visit_noapt), false);
            findViewById(R.id.visitReload).setVisibility(View.GONE);
            return;
        }
        initModel(app, session);
        findViewById(R.id.visitReload).setOnClickListener(v -> model.reload());
        if (!model.busy.getValue()) model.reload();
        model.busy.observe(this, this::render);
    }

    private void initViews() {
        setContentView(R.layout.activity_visits);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.visitRoot));
        list = findViewById(R.id.visitList);
        findViewById(R.id.visitBack).setOnClickListener(v -> finish());
    }

    private void initModel(AppContainer app, SessionManager session) {
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new VisitViewModel(
                                                        app.getVisitRepository(),
                                                        session.getUid(),
                                                        session.getApartmentId(),
                                                        admin));
                                    }
                                })
                        .get(VisitViewModel.class);
    }

    private void addLabel(LinearLayout parent, String text, boolean title) {
        int layout = title ? R.layout.item_section_title : R.layout.item_section_detail;
        TextView view = (TextView) getLayoutInflater().inflate(layout, parent, false);
        view.setText(text);
        parent.addView(view);
    }

    private void addAction(LinearLayout parent, int text, Runnable click) {
        Button b = (Button) getLayoutInflater().inflate(R.layout.member_action, parent, false);
        b.setText(text);
        b.setOnClickListener(v -> click.run());
        parent.addView(b);
    }

    private void render(boolean loading) {
        list.removeAllViews();
        findViewById(R.id.visitReload).setEnabled(!loading);
        if (loading) {
            addLabel(list, getString(R.string.visit_busy), false);
            return;
        }
        if (model.failed) addLabel(list, getString(R.string.visit_error), true);
        if (model.missing) addLabel(list, getString(R.string.visit_invalid), true);
        if (admin) {
            addAction(
                    list,
                    R.string.visit_scan,
                    () ->
                            scan.launch(
                                    new ScanOptions()
                                            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                            .setBeepEnabled(false)
                                            .setOrientationLocked(false)
                                            .setPrompt(getString(R.string.visit_prompt))));
            addAction(list, R.string.visit_manual, () -> input(false));
            addAction(list, R.string.visit_filter, () -> input(true));
            addLabel(
                    list,
                    model.filter.isEmpty() ? getString(R.string.visit_all) : model.filter,
                    false);
        } else addAction(list, R.string.visit_add, this::showVisitForm);
        addLabel(list, getString(R.string.visit_history), true);
        int count = 0;
        for (Visit v : model.visits) {
            if (!model.filter.isEmpty() && !v.apartmentId.equalsIgnoreCase(model.filter)) continue;
            addVisitCard(v);
            count++;
        }
        if (count == 0) addLabel(list, getString(R.string.visit_empty), false);
        if (model.scanned != null) {
            Visit v = model.scanned;
            model.scanned = null;
            int status = status(v);
            confirm(
                    v,
                    status == R.string.visit_ready
                            ? "INSIDE"
                            : status == R.string.visit_inside ? "LEFT" : null);
        }
        if (model.failed && model.draft != null) showVisitForm();
    }

    private int status(Visit v) {
        switch (v.state) {
            case "CANCELLED":
                return R.string.visit_cancelled;
            case "LEFT":
                return R.string.visit_left;
            case "INSIDE":
                return R.string.visit_inside;
            default:
                Date now = new Date();
                if (!now.before(v.expires)) return R.string.visit_expired;
                return now.before(v.arrival) ? R.string.visit_early : R.string.visit_ready;
        }
    }

    private String date(Date d) {
        return FMT.format(d.toInstant());
    }

    private String info(Visit v) {
        String details =
                getString(R.string.visit_guest, v.name, v.apartmentId)
                        + "\n"
                        + v.phone
                        + "\n"
                        + getString(R.string.visit_window, date(v.arrival), date(v.expires));
        if (v.enteredAt != null) details += "\n" + getString(R.string.visit_in, date(v.enteredAt));
        if (v.exitedAt != null) details += "\n" + getString(R.string.visit_out, date(v.exitedAt));
        if (v.cancelledAt != null)
            details += "\n" + getString(R.string.visit_cancel_time, date(v.cancelledAt));
        return details;
    }

    private void addVisitCard(Visit v) {
        LinearLayout box =
                (LinearLayout) getLayoutInflater().inflate(R.layout.item_member, list, false);
        list.addView(box);
        addLabel(box, getString(status(v)), true);
        addLabel(box, info(v), false);
        if (!admin && "READY".equals(v.state) && status(v) != R.string.visit_expired) {
            addAction(box, R.string.visit_qr, () -> showQrCode(v));
            addAction(box, R.string.visit_cancel, () -> confirm(v, "CANCELLED"));
        }
        if (admin && "INSIDE".equals(v.state))
            addAction(box, R.string.visit_exit, () -> confirm(v, "LEFT"));
    }

    private void confirm(Visit v, String next) {
        MaterialAlertDialogBuilder b =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(status(v))
                        .setNegativeButton(R.string.visit_close, null);
        String message = info(v);
        if (next != null) {
            int text =
                    "INSIDE".equals(next)
                            ? R.string.visit_enter
                            : "LEFT".equals(next) ? R.string.visit_exit : R.string.visit_cancel;
            message +=
                    "\n\n"
                            + getString(
                                    "CANCELLED".equals(next)
                                            ? R.string.visit_cancel_hint
                                            : R.string.visit_entry_hint);
            b.setPositiveButton(text, (dialog, i) -> model.change(v, next));
        }
        b.setMessage(message).show();
    }

    private void showQrCode(Visit v) {
        if (status(v) == R.string.visit_expired) {
            model.reload();
            return;
        }
        ImageView image =
                (ImageView) getLayoutInflater().inflate(R.layout.dialog_image_preview, null);
        image.setContentDescription(getString(R.string.visit_code, v.id));
        try {
            image.setImageBitmap(
                    new BarcodeEncoder().encodeBitmap(v.id, BarcodeFormat.QR_CODE, 640, 640));
        } catch (WriterException e) {
            Toast.makeText(this, R.string.visit_error, Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(v.name)
                .setMessage(
                        getString(R.string.visit_qr_hint)
                                + "\n"
                                + getString(R.string.visit_code, v.id))
                .setView(image)
                .setPositiveButton(R.string.visit_close, null)
                .show();
    }

    private void input(boolean filter) {
        EditText field = (EditText) getLayoutInflater().inflate(R.layout.dialog_visit_code, null);
        field.setHint(filter ? R.string.visit_filter : R.string.visit_manual);
        MaterialAlertDialogBuilder b =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(filter ? R.string.visit_filter : R.string.visit_manual)
                        .setView(field)
                        .setNegativeButton(R.string.visit_close, null)
                        .setPositiveButton(
                                filter ? R.string.visit_apply : R.string.visit_check,
                                (d, i) -> {
                                    String text = field.getText().toString().trim();
                                    if (filter) {
                                        model.filter = text;
                                        render(false);
                                    } else lookupVisit(text);
                                });
        if (filter) {
            field.setText(model.filter);
            b.setNeutralButton(
                    R.string.visit_all,
                    (d, i) -> {
                        model.filter = "";
                        render(false);
                    });
        }
        b.show();
    }

    private void lookupVisit(String raw) {
        String code = raw.replace(" ", "").toUpperCase(Locale.ROOT);
        if (code.matches("[A-F0-9]{16}")) model.lookup(code);
        else Toast.makeText(this, R.string.visit_invalid, Toast.LENGTH_LONG).show();
    }

    private void time(Button button, int title, Date value, Consumer<Date> assign) {
        button.setText(getString(title) + " · " + date(value));
        button.setOnClickListener(
                v -> {
                    ZonedDateTime t = value.toInstant().atZone(VN);
                    new DatePickerDialog(
                                    this,
                                    (picker, y, m, d) ->
                                            new TimePickerDialog(
                                                            this,
                                                            (clock, h, min) -> {
                                                                Date selected =
                                                                        Date.from(
                                                                                LocalDateTime.of(
                                                                                                y,
                                                                                                m
                                                                                                        + 1,
                                                                                                d,
                                                                                                h,
                                                                                                min)
                                                                                        .atZone(VN)
                                                                                        .toInstant());
                                                                assign.accept(selected);
                                                                time(
                                                                        button, title, selected,
                                                                        assign);
                                                            },
                                                            t.getHour(),
                                                            t.getMinute(),
                                                            true)
                                                    .show(),
                                    t.getYear(),
                                    t.getMonthValue() - 1,
                                    t.getDayOfMonth())
                            .show();
                });
    }

    private void showVisitForm() {
        Visit v = model.draft == null ? new Visit() : model.draft;
        if (v.arrival == null) {
            v.arrival = new Date(System.currentTimeMillis() / 60000 * 60000);
            v.expires = new Date(v.arrival.getTime() + 7200000);
        }
        View panel = getLayoutInflater().inflate(R.layout.dialog_visit, null);
        EditText name = panel.findViewById(R.id.visitName),
                phone = panel.findViewById(R.id.visitPhone);
        TextView error = panel.findViewById(R.id.visitError);
        name.setText(v.name);
        phone.setText(v.phone);
        if (model.draft != null) error.setText(R.string.visit_error);
        setupVisitTimes(panel, v);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.visit_add)
                        .setView(panel)
                        .setPositiveButton(R.string.visit_create, null)
                        .setNegativeButton(R.string.visit_close, null)
                        .show();
        model.draft = null;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> submitVisit(dialog, v));
    }

    private void submitVisit(AlertDialog dialog, Visit v) {
        EditText name = dialog.findViewById(R.id.visitName);
        EditText phone = dialog.findViewById(R.id.visitPhone);
        TextView error = dialog.findViewById(R.id.visitError);
        v.name = name.getText().toString().trim();
        v.phone = phone.getText().toString().replaceAll("[ .()-]", "").replaceFirst("^\\+84", "0");
        if (v.name.isEmpty()) {
            name.setError(getString(R.string.visit_invalid_name));
            return;
        }
        if (!v.phone.matches("0[1-9][0-9]{8,9}")) {
            phone.setError(getString(R.string.visit_invalid_phone));
            return;
        }
        if (!v.expires.after(v.arrival) || !v.expires.after(new Date())) {
            error.setText(R.string.visit_invalid_time);
            return;
        }
        dialog.dismiss();
        model.submit(v);
    }

    private void setupVisitTimes(View panel, Visit v) {
        time(
                panel.findViewById(R.id.visitStart),
                R.string.visit_start,
                v.arrival,
                x -> v.arrival = x);
        time(panel.findViewById(R.id.visitEnd), R.string.visit_end, v.expires, x -> v.expires = x);
    }
}
