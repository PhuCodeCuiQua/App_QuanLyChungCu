package com.example.quanlychungcu.feature.auth.ui;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.auth.data.RegisterRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {
    private TextInputLayout tilDisplayName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etDisplayName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirmPassword;
    private MaterialButton btnRegister;
    private TextView tvBackToLogin;
    private View loadingView;
    private RegisterViewModel viewModel;
    private final OnBackPressedCallback loadingBackCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            // Chờ Firebase hoàn tất trước khi quay về màn hình đăng nhập.
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        applyInsets();
        setupViewModel();
        setupListeners();
        observeRegisterState();
    }

    private void initViews() {
        setContentView(R.layout.activity_auth_register);
        tilDisplayName = findViewById(R.id.tilDisplayName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etDisplayName = findViewById(R.id.etDisplayName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);
        loadingView = findViewById(R.id.viewLoading);
    }

    private void applyInsets() {
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.registerRoot));
    }

    private void setupViewModel() {
        AppContainer container = ChungCuApp.from(this);
        RegisterViewModel.Factory factory =
                new RegisterViewModel.Factory(container.getRegisterRepository());
        viewModel = new ViewModelProvider(this, factory).get(RegisterViewModel.class);
    }

    private void setupListeners() {
        getOnBackPressedDispatcher().addCallback(this, loadingBackCallback);
        tvBackToLogin.setOnClickListener(view -> finish());
        btnRegister.setOnClickListener(view -> {
            hideKeyboard();
            String displayName = inputText(etDisplayName).trim();
            String email = inputText(etEmail).trim();
            String password = inputText(etPassword);
            if (validateInput(displayName, email, password, inputText(etConfirmPassword))) {
                viewModel.register(displayName, email, password);
            }
        });
    }

    private void observeRegisterState() {
        viewModel.getRegisterState().observe(this, state -> {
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
                    new SuccessDialog().showNow(getSupportFragmentManager(), "register_success");
                    break;
                case ERROR:
                    setLoading(false);
                    viewModel.consumeState();
                    showRegisterError(state.getMessage());
                    break;
                case EMPTY:
                    break;
            }
        });
    }

    private boolean validateInput(String displayName, String email, String password,
                                  String confirmPassword) {
        tilDisplayName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);

        boolean valid = true;
        if (displayName.isEmpty() || displayName.length() > 60) {
            tilDisplayName.setError(getString(R.string.auth_register_name_invalid));
            valid = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.auth_email_invalid));
            valid = false;
        }
        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.auth_password_too_short));
            valid = false;
        }
        if (confirmPassword.isEmpty() || !password.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.auth_register_password_mismatch));
            valid = false;
        }
        return valid;
    }

    private String inputText(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        tvBackToLogin.setEnabled(!loading);
        tilDisplayName.setEnabled(!loading);
        tilEmail.setEnabled(!loading);
        tilPassword.setEnabled(!loading);
        tilConfirmPassword.setEnabled(!loading);
        loadingBackCallback.setEnabled(loading);
        loadingView.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showRegisterError(String errorCode) {
        int message;
        switch (errorCode) {
            case RegisterRepository.ERR_EMAIL_EXISTS:
                message = R.string.auth_register_email_exists;
                break;
            case RegisterRepository.ERR_WEAK_PASSWORD:
                message = R.string.auth_register_weak_password;
                break;
            case RegisterRepository.ERR_INVALID_EMAIL:
                message = R.string.auth_email_invalid;
                break;
            case RegisterRepository.ERR_NETWORK:
                message = R.string.auth_error_network;
                break;
            case RegisterRepository.ERR_PROFILE_FAILED:
                message = R.string.auth_register_profile_failed;
                break;
            default:
                message = R.string.auth_register_unknown;
                break;
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void hideKeyboard() {
        View currentFocus = getCurrentFocus();
        if (currentFocus != null) {
            InputMethodManager inputMethodManager = getSystemService(InputMethodManager.class);
            inputMethodManager.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
        }
    }

    public static class SuccessDialog extends DialogFragment {
        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle savedInstanceState) {
            setCancelable(false);
            return new MaterialAlertDialogBuilder(requireContext())
                    .setMessage(R.string.auth_register_success)
                    .setPositiveButton(R.string.auth_register_ok,
                            (dialog, which) -> requireActivity().finish())
                    .create();
        }
    }
}
