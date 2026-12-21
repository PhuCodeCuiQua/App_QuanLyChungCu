package com.example.quanlychungcu.feature.home.ui;

import android.content.Intent;
import com.example.quanlychungcu.feature.chat.ui.ChatAlerts;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.ui.ConfirmDialog;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.auth.ui.LoginActivity;
import com.example.quanlychungcu.feature.auth.ui.SplashActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.bottomsheet.BottomSheetDialog;

abstract class HomeActivity extends AppCompatActivity {
    private ChatAlerts chatAlerts;
    private SessionManager sessionManager;
    private TextView displayNameView;
    private final OnBackPressedCallback servicesBack = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() {
            showServices(false);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        applyInsets();
        setupMenu();
        setupTabs(savedInstanceState);
        setupLogout();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!showCurrentSession()) {
            returnToAuth();
        } else if (chatAlerts == null) {
            chatAlerts = new ChatAlerts(findViewById(R.id.btnHomeChat),
                    ChungCuApp.from(this).getChatRepository(), sessionManager);
        } else chatAlerts.refresh();
    }

    protected abstract int getHomeLayout();

    protected abstract String getRequiredRole();

    protected abstract void setupMenu();

    protected final void bindRoute(int viewId, String route) {
        findViewById(viewId).setOnClickListener(view -> Routes.open(this, route));
    }

    private void initViews() {
        setContentView(getHomeLayout());
        sessionManager = ChungCuApp.from(this).getSessionManager();
        displayNameView = findViewById(R.id.tvHomeDisplayName);
    }

    private void applyInsets() {
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.homeRoot));
    }

    private void setupTabs(Bundle state) {
        getOnBackPressedDispatcher().addCallback(this, servicesBack);
        bindRoute(R.id.btnHomeHotline, Routes.HOTLINE);
        bindRoute(R.id.btnHomeMembers, Routes.MEMBERS);
        bindRoute(R.id.btnHomeVisits, Routes.VISITS);
        bindRoute(R.id.btnServiceVisits, Routes.VISITS);
        bindRoute(R.id.btnServiceMembers, Routes.MEMBERS);
        bindRoute(R.id.btnHomeChat, Routes.CHAT);
        bindRoute(R.id.btnHomeRating, Routes.RATINGS);
        bindRoute(R.id.btnHomeSurvey, Routes.SURVEYS);
        findViewById(R.id.btnHomeOverviewTab).setOnClickListener(view -> showServices(false));
        findViewById(R.id.btnHomeServicesTab).setOnClickListener(view -> showServices(true));
        findViewById(R.id.btnHomeAllServices).setOnClickListener(view -> showServices(true));
        int[] serviceIds = {R.id.btnHomeParking, R.id.btnHomeMove, R.id.btnHomeCardRequest,
                R.id.btnHomeAmenity, R.id.btnHomePoolInfo, R.id.btnHomeGymInfo};
        for (int id : serviceIds) {
            MaterialButton row = findViewById(id);
            if (row == null) continue;
            String title = row.getText().toString();
            SpannableString label = new SpannableString(title + "\n" + row.getTag());
            label.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new ForegroundColorSpan(getColor(R.color.portal_muted)),
                    title.length() + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            row.setText(label);
        }
        showServices(state != null && state.getBoolean("homeServicesVisible"));
    }

    private void showServices(boolean visible) {
        findViewById(R.id.homeOverview).setVisibility(visible ? View.GONE : View.VISIBLE);
        findViewById(R.id.homeServices).setVisibility(visible ? View.VISIBLE : View.GONE);
        servicesBack.setEnabled(visible);
        updateTab(R.id.btnHomeOverviewTab, !visible);
        updateTab(R.id.btnHomeServicesTab, visible);
    }

    private void updateTab(int id, boolean selected) {
        MaterialButton tab = findViewById(id);
        tab.setSelected(selected);
        tab.setBackgroundTintList(ColorStateList.valueOf(
                getColor(selected ? R.color.portal_soft : android.R.color.transparent)));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("homeServicesVisible", servicesBack.isEnabled());
    }

    protected final void bindWalkIn(int id, int title) {
        findViewById(id).setOnClickListener(view -> {
            BottomSheetDialog sheet = new BottomSheetDialog(this);
            View content = getLayoutInflater().inflate(R.layout.sheet_home_walk_in, null);
            ((TextView) content.findViewById(R.id.tvHomeWalkInTitle)).setText(title);
            content.findViewById(R.id.btnHomeWalkInClose).setOnClickListener(button -> sheet.dismiss());
            sheet.setContentView(content);
            sheet.setCanceledOnTouchOutside(true);
            sheet.show();
        });
    }

    @Override protected void onDestroy() {
        if (chatAlerts != null) chatAlerts.stop(!sessionManager.hasSession());
        super.onDestroy();
    }

    private void setupLogout() {
        findViewById(R.id.btnHomeLogout).setOnClickListener(view ->
                ConfirmDialog.show(this, getString(R.string.home_logout),
                        getString(R.string.home_logout_message), this::logout));
    }

    private boolean showCurrentSession() {
        if (!sessionManager.isSignedIn() || !sessionManager.hasSession()
                || !UserStatus.ACTIVE.equals(sessionManager.getStatus())
                || !getRequiredRole().equals(sessionManager.getRole())) {
            return false;
        }

        String name = sessionManager.getDisplayName();
        if (name != null && !name.trim().isEmpty()) displayNameView.setText(name);
        String apartment = sessionManager.getApartmentId();
        if (Role.RESIDENT.equals(getRequiredRole()) && apartment != null && !apartment.isEmpty()) {
            ((TextView) findViewById(R.id.tvHomeContext)).setText(getString(R.string.portal_apartment, apartment));
        }
        return true;
    }

    private void logout() {
        sessionManager.logout();
        openAuthScreen(LoginActivity.class);
    }

    private void returnToAuth() {
        sessionManager.clear();
        if (sessionManager.isSignedIn()) {
            openAuthScreen(SplashActivity.class);
        } else {
            openAuthScreen(LoginActivity.class);
        }
    }

    private void openAuthScreen(Class<? extends AppCompatActivity> activity) {
        Intent intent = new Intent(this, activity);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
