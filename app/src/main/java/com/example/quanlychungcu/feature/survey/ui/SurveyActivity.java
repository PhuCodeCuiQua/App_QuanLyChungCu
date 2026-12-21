package com.example.quanlychungcu.feature.survey.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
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
import com.example.quanlychungcu.feature.survey.model.Survey;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

public final class SurveyActivity extends AppCompatActivity {
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy").withZone(VN);
    private SurveyViewModel model;
    private String uid;
    private boolean admin;
    private LinearLayout rows;
    private EditText question, options;
    private TextView status;
    private Button deadline;
    private View form;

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
        uid = session.getUid();
        model = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override public <T extends ViewModel> T create(Class<T> type) {
                return type.cast(new SurveyViewModel(app.getSurveyRepository()));
            }
        }).get(SurveyViewModel.class);
        initViews();
        if (admin) setupForm(state);
        observe();
        if (model.rows.getValue() == null) model.load();
    }

    private void initViews() {
        setContentView(R.layout.activity_survey);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.surveyRoot));
        rows = findViewById(R.id.surveyRows);
        status = findViewById(R.id.surveyStatus);
        ((TextView) findViewById(R.id.surveyIntro)).setText(admin ? R.string.survey_admin : R.string.survey_resident);
        findViewById(R.id.surveyBack).setOnClickListener(v -> finish());
        findViewById(R.id.surveyRefresh).setOnClickListener(v -> model.load());
    }

    private void setupForm(Bundle state) {
        form = findViewById(R.id.surveyForm);
        question = findViewById(R.id.surveyQuestion);
        options = findViewById(R.id.surveyOptions);
        deadline = findViewById(R.id.surveyDeadline);
        Button toggle = findViewById(R.id.surveyNew);
        toggle.setVisibility(View.VISIBLE);
        toggle.setOnClickListener(v -> form.setVisibility(form.isShown() ? View.GONE : View.VISIBLE));
        if (state != null && state.getBoolean("form")) {
            form.setVisibility(View.VISIBLE);
            model.deadline = state.getLong("end");
            if (model.deadline > 0) showDeadline();
        }
        deadline.setOnClickListener(v -> pickDeadline());
        findViewById(R.id.surveyPublish).setOnClickListener(v -> publish());
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (form != null) {
            state.putBoolean("form", form.isShown());
            state.putLong("end", model.deadline);
        }
    }

    private void pickDeadline() {
        ZonedDateTime initial = model.deadline > 0 ? Instant.ofEpochMilli(model.deadline).atZone(VN)
                : ZonedDateTime.now(VN).plusDays(1);
        new DatePickerDialog(this, (picker, year, month, day) ->
                new TimePickerDialog(this, (clock, hour, minute) -> {
                    model.deadline = ZonedDateTime.of(year, month + 1, day, hour, minute, 0, 0, VN)
                            .toInstant().toEpochMilli();
                    showDeadline();
                }, initial.getHour(), initial.getMinute(), true).show(),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    private void showDeadline() {
        deadline.setText(getString(R.string.survey_until, FORMAT.format(Instant.ofEpochMilli(model.deadline))));
    }

    private void publish() {
        Survey survey = new Survey();
        survey.question = question.getText().toString().trim();
        survey.options = Survey.options(options.getText().toString());
        survey.deadline = new Date(model.deadline);
        if (survey.question.isEmpty()) question.setError(getString(R.string.survey_required));
        else if (survey.options.isEmpty()) options.setError(getString(R.string.survey_hint));
        else if (!survey.deadline.after(new Date())) message(R.string.survey_bad_deadline);
        else model.create(survey);
    }

    private void observe() {
        model.rows.observe(this, state -> {
            rows.removeAllViews();
            if (ready(state)) render(state.getData());
        });
        model.counts.observe(this, state -> {
            if (state != null && ready(state)) {
                showResults(model.selected, state.getData());
                model.counts.setValue(null);
            }
        });
        model.choice.observe(this, state -> {
            if (state != null && ready(state)) {
                showVote(model.selected, state.getData());
                model.choice.setValue(null);
            }
        });
        model.write.observe(this, state -> {
            if (state == null) return;
            boolean busy = state.getStatus() == UiState.Status.LOADING;
            findViewById(R.id.surveyPublish).setEnabled(!busy);
            setRowsEnabled(!busy);
            if (busy) {
                status.setText(R.string.survey_loading);
                return;
            }
            status.setText("");
            if (state.getStatus() == UiState.Status.SUCCESS) {
                message(admin ? R.string.survey_created : R.string.survey_voted);
                if (admin) {
                    form.setVisibility(View.GONE);
                    question.setText("");
                    options.setText("");
                    model.deadline = 0;
                    deadline.setText(R.string.survey_deadline);
                }
                model.load();
            } else message(admin ? R.string.survey_create_error : R.string.survey_vote_error);
            model.write.setValue(null);
        });
    }

    private boolean ready(UiState<?> state) {
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        setRowsEnabled(!loading);
        if (loading) status.setText(R.string.survey_loading);
        else if (state.getStatus() == UiState.Status.ERROR) status.setText(R.string.survey_error);
        else status.setText("");
        return state.getStatus() == UiState.Status.SUCCESS;
    }

    private void setRowsEnabled(boolean enabled) {
        findViewById(R.id.surveyRefresh).setEnabled(enabled);
        for (int i = 0; i < rows.getChildCount(); i++)
            rows.getChildAt(i).findViewById(R.id.surveyOpen).setEnabled(enabled);
    }

    private void render(List<Survey> surveys) {
        if (surveys.isEmpty()) status.setText(R.string.survey_empty);
        for (Survey survey : surveys) {
            View row = getLayoutInflater().inflate(R.layout.item_survey, rows, false);
            boolean open = survey.deadline.after(new Date());
            ((TextView) row.findViewById(R.id.surveyName)).setText(survey.question);
            ((TextView) row.findViewById(R.id.surveyTime)).setText(getString(
                    open ? R.string.survey_until : R.string.survey_expired, FORMAT.format(survey.deadline.toInstant())));
            Button action = row.findViewById(R.id.surveyOpen);
            action.setText(admin ? R.string.survey_results : open ? R.string.survey_open : R.string.survey_view);
            action.setOnClickListener(v -> model.open(survey, admin, uid));
            rows.addView(row);
        }
    }

    private void showVote(Survey survey, int choice) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(survey.question).setNegativeButton(R.string.survey_close, null);
        if (choice >= 0) {
            builder.setMessage(getString(R.string.survey_answer, survey.options.get(choice))).show();
        } else if (!survey.deadline.after(new Date())) {
            builder.setMessage(getString(R.string.survey_expired, FORMAT.format(survey.deadline.toInstant()))
                    + "\n\n" + String.join("\n", survey.options)).show();
        } else {
            AlertDialog dialog = builder.setSingleChoiceItems(survey.options.toArray(new String[0]), -1,
                    (d, index) -> ((AlertDialog) d).getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true))
                    .setPositiveButton(R.string.survey_send, (d, which) -> {
                        int index = ((AlertDialog) d).getListView().getCheckedItemPosition();
                        if (index >= 0) model.vote(uid, index);
                    }).show();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        }
    }

    private void showResults(Survey survey, int[] counts) {
        int total = Arrays.stream(counts).sum();
        StringBuilder text = new StringBuilder(getString(R.string.survey_total, total));
        for (int i = 0; i < counts.length; i++) {
            text.append("\n\n").append(getString(R.string.survey_count, survey.options.get(i),
                    counts[i], Survey.percent(counts[i], total)));
        }
        new MaterialAlertDialogBuilder(this).setTitle(survey.question).setMessage(text)
                .setPositiveButton(R.string.survey_close, null).show();
    }

    private void message(int text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
