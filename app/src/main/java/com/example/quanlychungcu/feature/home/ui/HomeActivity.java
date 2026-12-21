package com.example.quanlychungcu.feature.home.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.ConfirmDialog;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.amenities.ui.HoursSheet;
import com.example.quanlychungcu.feature.auth.ui.LoginActivity;
import com.example.quanlychungcu.feature.auth.ui.SplashActivity;
import com.example.quanlychungcu.feature.chat.ui.ChatAlerts;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;

abstract class HomeActivity extends AppCompatActivity {
    private int currentTab;
    private AccountViewModel account;
    private final ImageLoader avatars = new ImageLoader();
    private ChatAlerts chatAlerts;
    private SessionManager sessionManager;
    private TextView displayNameView;
    private final OnBackPressedCallback servicesBack =
            new OnBackPressedCallback(false) {
                @Override
                public void handleOnBackPressed() {
                    showTab(R.id.homeOverview);
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        applyInsets();
        setupMenu();
        setupAccount();
        setupTabs(savedInstanceState);
        setupLogout();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!showCurrentSession()) {
            returnToAuth();
        } else if (chatAlerts == null) {
            chatAlerts =
                    new ChatAlerts(
                            findViewById(R.id.btnHomeChat),
                            ChungCuApp.from(this).getChatRepository(),
                            sessionManager);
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
        bindSharedRoutes();
        findViewById(R.id.btnHomeOverviewTab)
                .setOnClickListener(view -> showTab(R.id.homeOverview));
        findViewById(R.id.btnHomeServicesTab)
                .setOnClickListener(view -> showTab(R.id.homeServices));
        findViewById(R.id.btnHomeAccountTab)
                .setOnClickListener(view -> showTab(R.id.homeAccount));
        findViewById(R.id.btnHomeAllServices)
                .setOnClickListener(view -> showTab(R.id.homeServices));
        showTab(state == null ? R.id.homeOverview : state.getInt("activeTab", R.id.homeOverview));
    }

    private void bindSharedRoutes() {
        bindRoute(R.id.btnHomeHotline, Routes.HOTLINE);
        bindRoute(R.id.btnHomeMembers, Routes.MEMBERS);
        bindRoute(R.id.btnHomeVisits, Routes.VISITS);
        bindRoute(R.id.btnServiceVisits, Routes.VISITS);
        bindRoute(R.id.btnServiceMembers, Routes.MEMBERS);
        bindRoute(R.id.btnHomeChat, Routes.CHAT);
        bindRoute(R.id.btnHomeRating, Routes.RATINGS);
        bindRoute(R.id.btnHomeSurvey, Routes.SURVEYS);
    }

    private void showTab(int id) {
        currentTab = id;
        for (int page : new int[] {R.id.homeOverview, R.id.homeServices, R.id.homeAccount}) {
            findViewById(page).setVisibility(page == id ? View.VISIBLE : View.GONE);
        }
        servicesBack.setEnabled(id != R.id.homeOverview);
        updateTab(R.id.btnHomeOverviewTab, id == R.id.homeOverview);
        updateTab(R.id.btnHomeServicesTab, id == R.id.homeServices);
        updateTab(R.id.btnHomeAccountTab, id == R.id.homeAccount);
        if (id == R.id.homeAccount
                && getLifecycle()
                        .getCurrentState()
                        .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) refreshAccount();
    }

    private void setupAccount() {
        account = new ViewModelProvider(this).get(AccountViewModel.class);
        bindRoute(R.id.btnHomeProfile, Routes.PROFILE);
        boolean resident = Role.RESIDENT.equals(getRequiredRole());
        TextView role = findViewById(R.id.accountRole);
        role.setText(resident ? R.string.home_resident_tag : R.string.account_admin);
        if (resident) setupResidence(role);
        observeProfile();
        setupSecurityActions();
    }

    private void setupResidence(TextView role) {
        findViewById(R.id.accountResidence).setVisibility(View.VISIBLE);
        bindRoute(R.id.accountUnit, Routes.MY_APARTMENT);
        bindRoute(R.id.accountMembers, Routes.MEMBERS);
        bindRoute(R.id.accountParking, Routes.PARKING);
        bindRoute(R.id.accountCards, Routes.RESIDENT_CARDS);
        TextView unit = findViewById(R.id.accountUnit);
        account.apartment.observe(
                this,
                apt ->
                        unit.setText(
                                apt == null
                                        ? getString(R.string.profile_no_apartment)
                                        : getString(
                                                R.string.account_unit,
                                                apt.getCode(),
                                                apt.getFloor(),
                                                java.text.NumberFormat.getInstance()
                                                        .format(apt.getAreaM2()))));
        account.head.observe(
                this,
                head -> role.setText(head ? R.string.account_head : R.string.home_resident_tag));
    }

    private void setupSecurityActions() {
        CompoundButton remember = findViewById(R.id.accountRemember);
        remember.setChecked(sessionManager.isRemembered());
        remember.setOnCheckedChangeListener((button, checked) -> sessionManager.remember(checked));
        findViewById(R.id.accountPassword).setOnClickListener(v -> changePassword());
    }

    private void observeProfile() {
        account.profile.observe(
                this,
                user -> {
                    ImageView image = findViewById(R.id.accountAvatar);
                    image.setTag(null);
                    image.setImageResource(R.drawable.ic_portal_avatar);
                    String url = user.getAvatarUrl();
                    if (url != null && !url.isEmpty())
                        avatars.load(image, url, image.getLayoutParams().width);
                });
        account.error.observe(
                this,
                message -> {
                    if (message == R.string.account_unit_error) {
                        ((TextView) findViewById(R.id.accountUnit)).setText(message);
                    } else Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                });
    }

    private void refreshAccount() {
        com.google.firebase.auth.FirebaseUser user =
                ChungCuApp.from(this).getAuth().getCurrentUser();
        if (user == null) {
            returnToAuth();
            return;
        }
        String email = user.getEmail();
        String name = sessionManager.getDisplayName();
        if (name == null || name.trim().isEmpty()) {
            name =
                    email != null && email.indexOf('@') > 0
                            ? email.substring(0, email.indexOf('@'))
                            : getString(R.string.account_title);
        }
        ((TextView) findViewById(R.id.accountName)).setText(name);
        ((TextView) findViewById(R.id.accountEmail)).setText(email);
        account.load(
                ChungCuApp.from(this),
                sessionManager.getUid(),
                Role.RESIDENT.equals(getRequiredRole()));
    }

    private void changePassword() {
        View form = getLayoutInflater().inflate(R.layout.dialog_password, null);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.account_password)
                        .setView(form)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.account_password, null)
                        .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> submitPassword(dialog, form));
    }

    private void submitPassword(AlertDialog dialog, View form) {
        View button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        EditText old = form.findViewById(R.id.oldPassword);
        EditText next = form.findViewById(R.id.newPassword);
        EditText confirm = form.findViewById(R.id.confirmPassword);
        TextView error = form.findViewById(R.id.passwordError);
        String current = old.getText().toString();
        String value = next.getText().toString();
        int invalid = AccountViewModel.validate(current, value, confirm.getText().toString());
        if (invalid != 0) {
            error.setText(invalid);
            return;
        }
        error.setText(null);
        button.setEnabled(false);
        dialog.setCancelable(false);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
        account.change(ChungCuApp.from(this), current, value)
                .addOnCompleteListener(
                        task -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (task.isSuccessful()) {
                                dialog.dismiss();
                                Toast.makeText(this, R.string.account_success, Toast.LENGTH_SHORT)
                                        .show();
                            } else {
                                button.setEnabled(true);
                                dialog.setCancelable(true);
                                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                                error.setText(
                                        task.getException()
                                                        instanceof
                                                        FirebaseAuthInvalidCredentialsException
                                                ? R.string.account_wrong
                                                : R.string.account_failure);
                            }
                        });
    }

    private void updateTab(int id, boolean selected) {
        findViewById(id).setSelected(selected);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("activeTab", currentTab);
    }

    protected final void bindWalkIn(int id, int title) {
        findViewById(id)
                .setOnClickListener(
                        view ->
                                HoursSheet.create(title == R.string.amenity_pool)
                                        .show(getSupportFragmentManager(), "amenityHours"));
    }

    @Override
    protected void onDestroy() {
        if (chatAlerts != null) chatAlerts.stop(!sessionManager.hasSession());
        super.onDestroy();
    }

    private void setupLogout() {
        findViewById(R.id.btnHomeLogout)
                .setOnClickListener(
                        view ->
                                ConfirmDialog.show(
                                        this,
                                        getString(R.string.home_logout),
                                        getString(R.string.home_logout_message),
                                        this::logout));
    }

    private boolean showCurrentSession() {
        if (!sessionManager.isSignedIn()
                || !sessionManager.hasSession()
                || !UserStatus.ACTIVE.equals(sessionManager.getStatus())
                || !getRequiredRole().equals(sessionManager.getRole())) {
            return false;
        }

        if (currentTab == R.id.homeAccount) refreshAccount();
        String name = sessionManager.getDisplayName();
        if (name != null && !name.trim().isEmpty()) displayNameView.setText(name);
        String apartment = sessionManager.getApartmentId();
        if (Role.RESIDENT.equals(getRequiredRole()) && apartment != null && !apartment.isEmpty()) {
            ((TextView) findViewById(R.id.tvHomeContext))
                    .setText(getString(R.string.portal_apartment, apartment));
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
