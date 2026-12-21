package com.example.quanlychungcu.feature.notifications.ui;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.announcement.ui.NewsSearch;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository.Entry;

import java.text.DateFormat;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ResidentNotificationsActivity extends AppCompatActivity {
    private ResidentNotificationsViewModel model;
    private SharedPreferences preferences;
    private String readPreference;
    private LinearLayout list;
    private TextView message;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        if (!session.hasSession()
                || !session.isSignedIn()
                || !Role.RESIDENT.equals(session.getRole())
                || !UserStatus.ACTIVE.equals(session.getStatus())) {
            finish();
            return;
        }
        initViews(session);
        initModel(app, session);
        observeNotifications();
    }

    private void initViews(SessionManager session) {
        setContentView(R.layout.activity_resident_notifications);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.notificationRoot));
        preferences =
                getSharedPreferences(ResidentNotificationRepository.PREFERENCES, MODE_PRIVATE);
        readPreference = ResidentNotificationRepository.readKey(session.getUid());
        list = findViewById(R.id.notificationRows);
        message = findViewById(R.id.tvNotificationMessage);
        findViewById(R.id.btnNotificationBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnNotificationReadAll)
                .setOnClickListener(
                        view -> {
                            List<Entry> entries = model.rows.getValue();
                            if (entries == null) return;
                            Set<String> read = new HashSet<>();
                            for (Entry entry : entries) read.add(entry.key);
                            preferences.edit().putStringSet(readPreference, read).apply();
                            render(entries);
                        });
        findViewById(R.id.btnNotificationRefresh)
                .setOnClickListener(
                        view -> {
                            model.stop();
                            model.start();
                        });
    }

    private void observeNotifications() {
        NewsSearch.watch(
                this,
                () -> {
                    if (model.rows.getValue() != null) render(model.rows.getValue());
                });
        model.rows.observe(this, this::render);
        model.loading.observe(this, ignored -> renderMessage());
        model.error.observe(this, ignored -> renderMessage());
    }

    private void initModel(AppContainer app, SessionManager session) {
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new ResidentNotificationsViewModel(
                                                        new ResidentNotificationRepository(
                                                                app.getFirestore()),
                                                        session.getUid(),
                                                        session.getApartmentId()));
                                    }
                                })
                        .get(ResidentNotificationsViewModel.class);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (model != null) model.start();
    }

    @Override
    protected void onStop() {
        if (model != null) model.stop();
        super.onStop();
    }

    private void renderMessage() {
        if (Boolean.TRUE.equals(model.error.getValue())) {
            message.setText(R.string.notification_partial_error);
        } else if (Boolean.TRUE.equals(model.loading.getValue())) {
            message.setText(R.string.notification_loading);
        } else if (list.getChildCount() == 0) {
            message.setText(
                    NewsSearch.query(this).isEmpty()
                            ? R.string.notification_empty
                            : R.string.news_none);
        } else {
            message.setText("");
        }
        message.setVisibility(message.length() == 0 ? View.GONE : View.VISIBLE);
    }

    private void render(List<Entry> entries) {
        Set<String> read = preferences.getStringSet(readPreference, Collections.emptySet());
        list.removeAllViews();
        DateFormat dates =
                DateFormat.getDateTimeInstance(
                        DateFormat.MEDIUM, DateFormat.SHORT, new Locale("vi", "VN"));
        String term = NewsSearch.query(this);
        int unread = 0;
        for (Entry item : entries) {
            View row =
                    getLayoutInflater().inflate(R.layout.item_resident_notification, list, false);
            ((TextView) row.findViewById(R.id.tvNotificationTitle)).setText(title(item));
            String body = dates.format(item.time);
            if (item.reason != null && !item.reason.isEmpty()) {
                body += "\n" + getString(R.string.notification_reason, item.reason);
            }
            ((TextView) row.findViewById(R.id.tvNotificationDetails)).setText(body);
            if (!read.contains(item.key)) {
                unread++;
                row.findViewById(R.id.tvNotificationUnread).setVisibility(View.VISIBLE);
            }
            if (!term.isEmpty() && !NewsSearch.normalize(title(item) + " " + body).contains(term))
                continue;
            row.setOnClickListener(view -> open(item));
            list.addView(row);
        }
        ((TextView) findViewById(R.id.tvNotificationUnreadCount))
                .setText(getString(R.string.notification_unread_count, unread));
        renderMessage();
    }

    private String title(Entry item) {
        String value = item.label == null ? "" : item.label;
        String decision =
                getString(
                        "REJECTED".equals(item.status)
                                ? R.string.notification_rejected
                                : R.string.notification_approved);
        switch (item.kind) {
            case INVOICE:
                return getString(R.string.notification_invoice, value);
            case TICKET:
                return getString(
                        R.string.notification_ticket,
                        value,
                        getString(
                                "RESOLVED".equals(item.status)
                                        ? R.string.notification_resolved
                                        : R.string.notification_in_progress));
            case PARKING:
                return getString(R.string.notification_parking, value, decision);
            case PARKING_ENDED:
                return getString(R.string.notification_parking_ended, value);
            case MOVING:
                if ("IN".equals(value) || "OUT".equals(value)) {
                    return getString(
                            R.string.move_decision,
                            getString("IN".equals(value) ? R.string.move_in : R.string.move_out),
                            decision);
                }
                return getString(R.string.notification_moving, decision);
            case CARD:
                return getString(R.string.notification_card, decision);
            case AMENITY:
                return getString(R.string.notification_amenity, decision);
            default:
                throw new IllegalStateException();
        }
    }

    private void open(Entry item) {
        Set<String> read =
                new HashSet<>(preferences.getStringSet(readPreference, Collections.emptySet()));
        read.add(item.key);
        preferences.edit().putStringSet(readPreference, read).apply();
        List<Entry> entries = model.rows.getValue();
        if (entries != null) render(entries);
        String route;
        switch (item.kind) {
            case INVOICE:
                route = Routes.INVOICE_RESIDENT;
                break;
            case TICKET:
                route = Routes.TICKET_LIST;
                break;
            case PARKING:
            case PARKING_ENDED:
                route = Routes.PARKING;
                break;
            case MOVING:
                route = Routes.MOVING;
                break;
            case CARD:
                route = Routes.RESIDENT_CARDS;
                break;
            case AMENITY:
                route = Routes.AMENITIES;
                break;
            default:
                return;
        }
        Routes.open(this, route);
    }
}
