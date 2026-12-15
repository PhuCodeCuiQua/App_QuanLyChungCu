package com.example.quanlychungcu.feature.home.ui;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.ConfirmDialog;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.auth.ui.LoginActivity;
import com.example.quanlychungcu.feature.auth.ui.SplashActivity;

abstract class HomeActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private TextView displayNameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        applyInsets();
        setupMenu();
        setupLogout();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!showCurrentSession()) {
            returnToAuth();
        }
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
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(nightMode != Configuration.UI_MODE_NIGHT_YES);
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
        if (name == null || name.trim().isEmpty()) {
            displayNameView.setVisibility(View.GONE);
        } else {
            displayNameView.setText(name);
            displayNameView.setVisibility(View.VISIBLE);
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
