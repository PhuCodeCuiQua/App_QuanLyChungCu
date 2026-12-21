package com.example.quanlychungcu.feature.rating.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.rating.model.Rating;

import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

public final class RatingActivity extends AppCompatActivity {
    private RatingViewModel model;
    private TextView message;
    private Spinner service;
    private EditText comment;
    private RatingBar stars;
    private LinearLayout report;
    private String[] labels;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        boolean admin = Role.ADMIN.equals(session.getRole());
        if (!session.hasSession()
                || !session.isSignedIn()
                || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))) {
            finish();
            return;
        }
        String ticket = getIntent().getStringExtra(IntentKeys.EXTRA_TICKET_ID);
        initModel(app, session, ticket);
        initViews();
        if (admin) setupReport();
        else setupForm();
    }

    private void initViews() {
        setContentView(R.layout.activity_rating);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.ratingRoot));
        labels = getResources().getStringArray(R.array.rating_services);
        message = findViewById(R.id.ratingMessage);
        findViewById(R.id.ratingBack).setOnClickListener(v -> finish());
    }

    private void initModel(AppContainer app, SessionManager session, String ticket) {
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new RatingViewModel(
                                                        app.getRatingRepository(),
                                                        session.getUid(),
                                                        ticket == null ? "" : ticket));
                                    }
                                })
                        .get(RatingViewModel.class);
    }

    private void setupForm() {
        findViewById(R.id.ratingForm).setVisibility(View.VISIBLE);
        stars = findViewById(R.id.ratingStars);
        comment = findViewById(R.id.ratingComment);
        service = findViewById(R.id.ratingService);
        TextView intro = findViewById(R.id.ratingIntro);
        if (model.ticketId.isEmpty()) {
            intro.setText(R.string.rating_note);
            setupServices();
        } else {
            service.setVisibility(View.GONE);
            ((TextView) findViewById(R.id.ratingTitle)).setText(R.string.rating_ticket);
            intro.setText(getIntent().getStringExtra("ticketTitle"));
        }
        stars.setOnRatingBarChangeListener(
                (bar, value, fromUser) -> {
                    TextView score = findViewById(R.id.ratingScore);
                    score.setText(
                            value == 0
                                    ? getString(R.string.rating_stars)
                                    : getString(R.string.rating_choice, (int) value));
                    findViewById(R.id.ratingSend).setEnabled(value > 0 && !bar.isIndicator());
                });
        findViewById(R.id.ratingSend)
                .setOnClickListener(
                        v ->
                                model.submit(
                                        (int) stars.getRating(),
                                        comment.getText().toString().trim()));
        findViewById(R.id.ratingReload).setOnClickListener(v -> model.load());
        model.own.observe(this, this::renderForm);
        if (model.own.getValue() == null) model.load();
    }

    private void setupServices() {
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        Arrays.copyOf(labels, labels.length - 1));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        service.setAdapter(adapter);
        service.setSelection(model.category);
        service.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onNothingSelected(AdapterView<?> parent) {}

                    public void onItemSelected(
                            AdapterView<?> parent, View view, int index, long id) {
                        if (model.category == index) return;
                        model.category = index;
                        stars.setRating(0);
                        comment.setText("");
                        model.load();
                    }
                });
    }

    private void renderForm(UiState<Rating> state) {
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        boolean error = state.getStatus() == UiState.Status.ERROR;
        Rating saved = state.getData();
        boolean editable = !loading && !error && saved == null;
        service.setEnabled(!loading);
        stars.setIsIndicator(!editable);
        comment.setEnabled(editable);
        comment.setVisibility(saved != null && saved.comment.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.ratingSend).setVisibility(saved == null ? View.VISIBLE : View.GONE);
        findViewById(R.id.ratingSend).setEnabled(editable && stars.getRating() > 0);
        findViewById(R.id.ratingReload).setVisibility(error ? View.VISIBLE : View.GONE);
        if (loading) message.setText(R.string.rating_loading);
        else if (error)
            message.setText(model.saving ? R.string.rating_failed : R.string.rating_error);
        else if (saved != null) {
            stars.setRating(saved.stars);
            comment.setText(saved.comment);
            message.setText(R.string.rating_saved);
        } else message.setText("");
    }

    private void setupReport() {
        report = findViewById(R.id.ratingReport);
        message.setVisibility(View.GONE);
        message = findViewById(R.id.tvRatingReportSummary);
        message.setVisibility(View.VISIBLE);
        findViewById(R.id.ratingIntro).setVisibility(View.GONE);
        findViewById(R.id.ratingPeriod).setVisibility(View.VISIBLE);
        findViewById(R.id.ratingPrev).setOnClickListener(v -> model.report(-1));
        findViewById(R.id.ratingNext).setOnClickListener(v -> model.report(1));
        findViewById(R.id.ratingReload).setOnClickListener(v -> model.report(0));
        model.reports.observe(
                this,
                state -> {
                    report.removeAllViews();
                    boolean ready = state.getStatus() != UiState.Status.LOADING;
                    findViewById(R.id.ratingPrev).setEnabled(ready);
                    findViewById(R.id.ratingNext)
                            .setEnabled(ready && model.period.isBefore(YearMonth.now(Rating.VN)));
                    findViewById(R.id.ratingNext)
                            .setAlpha(model.period.isBefore(YearMonth.now(Rating.VN)) ? 1f : 0.45f);
                    findViewById(R.id.ratingReload).setEnabled(ready);
                    ((TextView) findViewById(R.id.ratingMonth))
                            .setText(
                                    getString(
                                            R.string.rating_month,
                                            model.period.getMonthValue(),
                                            model.period.getYear()));
                    if (!ready) message.setText(R.string.rating_loading);
                    else if (state.getStatus() == UiState.Status.ERROR)
                        message.setText(R.string.rating_error);
                    else if (state.getData().isEmpty()) message.setText(R.string.rating_empty);
                    else renderReport(state.getData());
                });
        if (model.reports.getValue() == null) model.report(0);
    }

    private void renderReport(List<Rating> ratings) {
        Rating.Stats all = new Rating.Stats();
        Rating.Stats[] groups = new Rating.Stats[labels.length];
        Arrays.setAll(groups, i -> new Rating.Stats());
        List<String> codes = Arrays.asList(Rating.SERVICES);
        for (Rating item : ratings) {
            all.add(item.stars);
            groups[codes.indexOf(item.category)].add(item.stars);
        }
        message.setText(getString(R.string.rating_summary, all.average(), all.count));
        for (int i = 5; i >= 1; i--) {
            line(getString(R.string.rating_line, i, all.stars[i]), false);
            ProgressBar bar =
                    new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(all.count);
            bar.setProgress(all.stars[i]);
            report.addView(bar);
        }
        for (int i = 0; i < groups.length; i++) {
            Rating.Stats group = groups[i];
            if (group.count > 0)
                line(
                        getString(
                                R.string.rating_category, labels[i], group.average(), group.count),
                        true);
        }
        line(getString(R.string.rating_comments), false);
        boolean any = false;
        for (Rating item : ratings) {
            if (item.comment.isEmpty()) continue;
            any = true;
            line(
                    getString(
                            R.string.rating_detail,
                            labels[codes.indexOf(item.category)],
                            item.stars,
                            item.comment),
                    true);
        }
        if (!any) line(getString(R.string.rating_none), false);
    }

    private void line(String text, boolean card) {
        int layout = card ? R.layout.item_rating_card : R.layout.item_rating_summary;
        TextView view = (TextView) getLayoutInflater().inflate(layout, report, false);
        view.setText(text);
        report.addView(view);
    }
}
