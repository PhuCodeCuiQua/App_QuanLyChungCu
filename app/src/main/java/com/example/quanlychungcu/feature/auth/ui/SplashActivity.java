package com.example.quanlychungcu.feature.auth.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.auth.data.SplashRepository;

public class SplashActivity extends AppCompatActivity {
    private SplashViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        applyInsets();
        setupViewModel();
        observeState();
        viewModel.checkSession();
    }

    private void initViews() {
        setContentView(R.layout.activity_auth_splash);
    }

    private void applyInsets() {
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.splashRoot));
    }

    private void setupViewModel() {
        AppContainer container = ChungCuApp.from(this);
        SplashViewModel.Factory factory = new SplashViewModel.Factory(
                container.getSplashRepository(), container.getSessionManager());
        viewModel = new ViewModelProvider(this, factory).get(SplashViewModel.class);
    }

    private void observeState() {
        viewModel.getState().observe(this, state -> {
            switch (state.getStatus()) {
                case SUCCESS:
                    openDestination(state.getData());
                    break;
                case ERROR:
                    Toast.makeText(this, getErrorMessage(state.getMessage()), Toast.LENGTH_LONG).show();
                    openDestination(Routes.LOGIN);
                    break;
                case LOADING:
                case EMPTY:
                    break;
            }
        });
    }

    private void openDestination(String route) {
        Intent intent = Routes.getIntent(this, route);
        if (intent == null || intent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, R.string.common_feature_unavailable, Toast.LENGTH_LONG).show();
            viewModel.logout();
            intent = new Intent(this, LoginActivity.class);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private int getErrorMessage(String errorCode) {
        switch (errorCode) {
            case SplashViewModel.ERR_PENDING:
                return R.string.auth_splash_pending;
            case SplashViewModel.ERR_LOCKED:
                return R.string.auth_splash_locked;
            case SplashRepository.ERR_PROFILE:
                return R.string.auth_splash_invalid_profile;
            default:
                return R.string.auth_splash_load_failed;
        }
    }
}
