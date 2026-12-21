package com.example.quanlychungcu.feature.hotline.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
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
import com.example.quanlychungcu.feature.hotline.model.Hotline;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class HotlineActivity extends AppCompatActivity {
    private HotlineViewModel model;
    private boolean admin;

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
        initModel(app);
        setContentView(R.layout.activity_hotline);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.hotlineRoot));
        findViewById(R.id.hotlineBack).setOnClickListener(v -> finish());
        showEmergencyNumbers();
        observeContacts();
    }

    private void showEmergencyNumbers() {
        LinearLayout urgent = findViewById(R.id.hotlineEmergency);
        row(urgent, R.string.hotline_rescue, null, "112");
        row(urgent, R.string.hotline_police, null, "113");
        row(urgent, R.string.hotline_fire, null, "114");
        row(urgent, R.string.hotline_medical, null, "115");
    }

    private void observeContacts() {
        LinearLayout local = findViewById(R.id.hotlineLocal);
        Button status = findViewById(R.id.hotlineStatus);
        status.setOnClickListener(v -> model.listen());
        model.contacts.observe(
                this,
                result -> {
                    local.removeAllViews();
                    boolean failed = result.getStatus() == UiState.Status.ERROR;
                    status.setEnabled(failed);
                    status.setText(failed ? R.string.hotline_retry : R.string.hotline_loading);
                    status.setVisibility(result.getData() == null ? View.VISIBLE : View.GONE);
                    if (result.getData() == null) return;
                    row(local, R.string.hotline_office, "office", result.getData().get("office"));
                    row(
                            local,
                            R.string.hotline_security,
                            "security",
                            result.getData().get("security"));
                    row(
                            local,
                            R.string.hotline_technical,
                            "technical",
                            result.getData().get("technical"));
                });
        model.write.observe(
                this,
                result -> {
                    if (result.getStatus() == UiState.Status.ERROR)
                        Toast.makeText(this, R.string.hotline_failed, Toast.LENGTH_LONG).show();
                    if (result.getStatus() == UiState.Status.LOADING)
                        Toast.makeText(this, R.string.hotline_saving, Toast.LENGTH_SHORT).show();
                });
    }

    private void initModel(AppContainer app) {
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new HotlineViewModel(app.getHotlineRepository()));
                                    }
                                })
                        .get(HotlineViewModel.class);
    }

    private void row(LinearLayout parent, int label, String key, String phone) {
        View row = getLayoutInflater().inflate(R.layout.item_hotline, parent, false);
        ((TextView) row.findViewById(R.id.hotlineName)).setText(label);
        ((TextView) row.findViewById(R.id.hotlineNumber))
                .setText(phone == null ? getString(R.string.hotline_missing) : phone);
        Button action = row.findViewById(R.id.hotlineAction);
        if (admin && key != null) {
            action.setText(phone == null ? R.string.hotline_add : R.string.hotline_edit);
            action.setOnClickListener(v -> edit(label, key, phone));
        } else if (phone != null) {
            action.setText(R.string.hotline_call);
            action.setOnClickListener(
                    v -> {
                        try {
                            startActivity(
                                    new Intent(
                                            Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)));
                        } catch (ActivityNotFoundException e) {
                            Toast.makeText(this, R.string.hotline_unavailable, Toast.LENGTH_LONG)
                                    .show();
                        }
                    });
        } else action.setVisibility(View.GONE);
        action.setContentDescription(action.getText() + " " + getString(label));
        parent.addView(row);
    }

    private void edit(int label, String key, String phone) {
        android.view.View form = getLayoutInflater().inflate(R.layout.dialog_hotline_phone, null);
        EditText input = form.findViewById(R.id.hotlineInput);
        input.setText(phone);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(label)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.hotline_save, null);
        if (phone != null)
            builder.setNeutralButton(
                    R.string.hotline_remove,
                    (d, which) ->
                            new MaterialAlertDialogBuilder(this)
                                    .setMessage(
                                            getString(
                                                    R.string.hotline_confirm,
                                                    phone,
                                                    getString(label)))
                                    .setNegativeButton(android.R.string.cancel, null)
                                    .setPositiveButton(
                                            R.string.hotline_remove,
                                            (dialog, id) -> model.save(key, null))
                                    .show());
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                        v -> {
                            String number = Hotline.normalize(input.getText().toString());
                            if (!Hotline.valid(number)) {
                                input.setError(getString(R.string.hotline_invalid));
                                return;
                            }
                            model.save(key, number);
                            dialog.dismiss();
                        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        model.listen();
    }

    @Override
    protected void onStop() {
        model.stop();
        super.onStop();
    }
}
