package com.example.quanlychungcu.feature.auth.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.auth.data.AuthRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private TextView tvRegister;
    private MaterialButton btnForgotPassword;
    private FrameLayout loadingView;
    private LoginViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (openSplashForSavedSession()) {
            return;
        }
        initViews();
        applyInsets();
        setupViewModel();
        setupListeners();
        observeResetState();
        observeLoginState();
    }

    private boolean openSplashForSavedSession() {
        if (!isTaskRoot() || !Intent.ACTION_MAIN.equals(getIntent().getAction())
                || !ChungCuApp.from(this).getSessionManager().isSignedIn()) {
            return false;
        }
        if (!ChungCuApp.from(this).getSessionManager().isRemembered()) {
            ChungCuApp.from(this).getSessionManager().logout();
            return false;
        }
        openNextScreen();
        return true;
    }

    private void initViews() {
        setContentView(R.layout.activity_auth_login);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);
        btnForgotPassword = findViewById(R.id.btnForgotPassword);
        loadingView = findViewById(R.id.viewLoading);
    }

    private void applyInsets() {
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.loginRoot));
    }

    private void setupViewModel() {
        AppContainer container = ChungCuApp.from(this);
        LoginViewModel.Factory factory = new LoginViewModel.Factory(container.getAuthRepository());
        viewModel = new ViewModelProvider(this, factory).get(LoginViewModel.class);
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(view -> {
            hideKeyboard();
            if (validateInput()) {
                viewModel.login(etEmail.getText().toString().trim(), etPassword.getText().toString());
            }
        });
        btnForgotPassword.setOnClickListener(view -> showPasswordResetDialog());
        tvRegister.setOnClickListener(view -> Routes.open(this, Routes.REGISTER));
    }

    private void observeLoginState() {
        viewModel.getLoginState().observe(this, state -> {
            if (state == null) {
                return;
            }

            switch (state.getStatus()) {
                case LOADING:
                    setLoading(true);
                    break;
                case SUCCESS:
                    setLoading(false);
                    viewModel.consumeState();
                    ChungCuApp.from(this).getSessionManager().remember(
                            ((android.widget.CheckBox) findViewById(R.id.rememberLogin)).isChecked());
                    openNextScreen();
                    break;
                case ERROR:
                    setLoading(false);
                    viewModel.consumeState();
                    showLoginError(state.getMessage());
                    break;
                case EMPTY:
                    break;
            }
        });
    }

    private void showPasswordResetDialog() {
        hideKeyboard();
        View content = getLayoutInflater().inflate(R.layout.dialog_auth_password_reset, null);
        TextInputLayout resetLayout = content.findViewById(R.id.tilResetEmail);
        TextInputEditText resetEmail = content.findViewById(R.id.etResetEmail);
        resetEmail.setText(etEmail.getText());

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.auth_forgot_password)
                .setView(content)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.auth_reset_send, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String email = resetEmail.getText() == null
                            ? "" : resetEmail.getText().toString().trim();
                    resetLayout.setError(null);
                    if (validateEmail(email, resetLayout)) {
                        dialog.dismiss();
                        viewModel.resetPassword(email);
                    }
                }));
        dialog.show();
    }

    private void observeResetState() {
        viewModel.getResetState().observe(this, state -> {
            if (state == null) {
                return;
            }
            switch (state.getStatus()) {
                case LOADING:
                    setLoading(true);
                    break;
                case SUCCESS:
                    setLoading(false);
                    viewModel.consumeResetState();
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.auth_forgot_password)
                            .setMessage(R.string.auth_reset_requested)
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                    break;
                case ERROR:
                    setLoading(false);
                    viewModel.consumeResetState();
                    showResetError(state.getMessage());
                    break;
                case EMPTY:
                    break;
            }
        });
    }

    private void showResetError(String errorCode) {
        int message = R.string.auth_reset_failed;
        if (AuthRepository.ERR_NETWORK.equals(errorCode)) {
            message = R.string.auth_error_network;
        } else if (AuthRepository.ERR_TOO_MANY_REQUESTS.equals(errorCode)) {
            message = R.string.auth_error_too_many_requests;
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private boolean validateInput() {
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        tilEmail.setError(null);
        tilPassword.setError(null);

        if (!validateEmail(email, tilEmail)) {
            return false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.auth_password_empty));
            return false;
        }
        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.auth_password_too_short));
            return false;
        }
        return true;
    }

    private boolean validateEmail(String email, TextInputLayout emailLayout) {
        if (email.isEmpty()) {
            emailLayout.setError(getString(R.string.auth_email_empty));
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.auth_email_invalid));
            return false;
        }
        return true;
    }

    private void setLoading(boolean loading) {
        btnForgotPassword.setEnabled(!loading);
        tvRegister.setEnabled(!loading);
        btnLogin.setEnabled(!loading);
        tilEmail.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        tilPassword.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        loadingView.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void openNextScreen() {
        Intent intent = Routes.getIntent(this, Routes.SPLASH);
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        Toast.makeText(this, R.string.auth_login_success_pending, Toast.LENGTH_SHORT).show();
    }

    private void showLoginError(String errorCode) {
        int message;
        if (errorCode == null) {
            message = R.string.auth_error_unknown;
        } else {
            switch (errorCode) {
                case AuthRepository.ERR_INVALID_CREDENTIALS:
                    message = R.string.auth_error_invalid_credentials;
                    break;
                case AuthRepository.ERR_NETWORK:
                    message = R.string.auth_error_network;
                    break;
                case AuthRepository.ERR_TOO_MANY_REQUESTS:
                    message = R.string.auth_error_too_many_requests;
                    break;
                default:
                    message = R.string.auth_error_unknown;
                    break;
            }
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void hideKeyboard() {
        View currentFocus = getCurrentFocus();
        if (currentFocus != null) {
            InputMethodManager inputMethodManager =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            inputMethodManager.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
        }
    }
}
