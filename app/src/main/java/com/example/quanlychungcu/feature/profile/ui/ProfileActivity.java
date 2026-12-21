package com.example.quanlychungcu.feature.profile.ui;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.image.ImagePickerHelper;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.profile.data.ProfileRepository;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Objects;

public class ProfileActivity extends AppCompatActivity {
    private static final ImageLoader IMAGE_LOADER = new ImageLoader();
    private ProfileViewModel viewModel;
    private SessionManager session;
    private String uid;
    private boolean nameBound;
    private String renderedAvatarUrl;
    private TextInputLayout nameLayout;
    private TextInputEditText nameInput;
    private ImageView avatar;
    private View content;
    private View loading;
    private View error;
    private View saveName;
    private View pickAvatar;
    private final OnBackPressedCallback savingBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            // Đợi lưu hồ sơ hoàn tất.
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!setupSession()) {
            finish();
            return;
        }
        initViews();
        setupActions();
        observeState();
        if (viewModel.getProfile().getValue() == null) {
            viewModel.load();
        }
    }

    private boolean setupSession() {
        AppContainer container = ChungCuApp.from(this);
        session = container.getSessionManager();
        uid = session.getUid();
        if (uid == null || !session.isSignedIn() || (!Role.RESIDENT.equals(session.getRole()) && !Role.ADMIN.equals(session.getRole()))
                || !UserStatus.ACTIVE.equals(session.getStatus())) {
            return false;
        }
        ProfileViewModel.Factory factory = new ProfileViewModel.Factory(container.getProfileRepository(), uid);
        viewModel = new ViewModelProvider(this, factory).get(ProfileViewModel.class);
        return true;
    }

    private void initViews() {
        setContentView(R.layout.activity_profile);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.profileRoot));
        nameLayout = findViewById(R.id.tilProfileName);
        nameInput = findViewById(R.id.etProfileName);
        avatar = findViewById(R.id.ivProfileAvatar);
        content = findViewById(R.id.profileContent);
        loading = findViewById(R.id.viewLoading);
        error = findViewById(R.id.viewError);
        saveName = findViewById(R.id.btnProfileSaveName);
        pickAvatar = findViewById(R.id.btnProfileAvatar);
        ((TextView) findViewById(R.id.tvErrorMessage)).setText(R.string.profile_load_failed);
    }

    private void setupActions() {
        getOnBackPressedDispatcher().addCallback(this, savingBack);
        ImagePickerHelper picker = new ImagePickerHelper(this, uris -> {
            if (uris.size() == 1) {
                viewModel.saveAvatar(getApplicationContext(), uris.get(0));
            } else if (uris.size() > 1) {
                Toast.makeText(this, R.string.profile_one_avatar, Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.btnProfileBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(view -> viewModel.load());
        saveName.setOnClickListener(view -> submitName());
        pickAvatar.setOnClickListener(view -> picker.launch());
    }

    private void observeState() {
        viewModel.getProfile().observe(this, state -> {
            boolean available = state.getStatus() == UiState.Status.SUCCESS;
            show(content, available);
            show(error, state.getStatus() == UiState.Status.ERROR);
            renderBusy();
            if (available) {
                bindProfile(state.getData());
            }
        });
        viewModel.getOperation().observe(this, this::renderOperation);
    }

    private void bindProfile(User user) {
        if (!nameBound) {
            nameInput.setText(user.getDisplayName());
            nameBound = true;
        }
        String email = user.getEmail();
        ((TextView) findViewById(R.id.tvProfileEmail)).setText(email == null || email.trim().isEmpty()
                ? getString(R.string.profile_no_email) : getString(R.string.profile_email, email));
        findViewById(R.id.tvProfileApartment).setVisibility(Role.ADMIN.equals(session.getRole()) ? View.GONE : View.VISIBLE);
        String apartment = user.getApartmentId();
        ((TextView) findViewById(R.id.tvProfileApartment)).setText(apartment == null
                ? getString(R.string.profile_no_apartment) : getString(R.string.profile_apartment, apartment));
        String url = user.getAvatarUrl();
        if (!Objects.equals(url, renderedAvatarUrl)) {
            renderedAvatarUrl = url;
            avatar.setTag(null);
            avatar.setImageResource(R.drawable.ic_portal_avatar);
            if (url != null && !url.isEmpty()) {
                IMAGE_LOADER.load(avatar, url, avatar.getLayoutParams().width);
            }
        }
    }

    private void submitName() {
        String name = Objects.requireNonNull(nameInput.getText()).toString().trim();
        nameLayout.setError(null);
        int length = name.codePointCount(0, name.length());
        if (length < 1 || length > 60) {
            nameLayout.setError(getString(R.string.profile_name_invalid));
            return;
        }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(nameInput.getWindowToken(), 0);
        viewModel.saveName(name);
    }

    private void renderBusy() {
        UiState<User> profile = viewModel.getProfile().getValue();
        UiState<ProfileViewModel.Change> saving = viewModel.getOperation().getValue();
        boolean busy = saving != null && saving.getStatus() == UiState.Status.LOADING;
        show(loading, busy || profile == null || profile.getStatus() == UiState.Status.LOADING);
        savingBack.setEnabled(busy);
        findViewById(R.id.btnProfileBack).setEnabled(!busy);
        nameLayout.setEnabled(!busy);
        saveName.setEnabled(!busy);
        pickAvatar.setEnabled(!busy);
    }

    private void renderOperation(UiState<ProfileViewModel.Change> state) {
        renderBusy();
        if (state == null || state.getStatus() == UiState.Status.LOADING) {
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            if (state.getData() == ProfileViewModel.Change.NAME) {
                User user = viewModel.getProfile().getValue().getData();
                nameInput.setText(user.getDisplayName());
                if (uid.equals(session.getUid())) {
                    session.setDisplayName(user.getDisplayName());
                }
                Toast.makeText(this, R.string.profile_name_saved, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.profile_avatar_saved, Toast.LENGTH_SHORT).show();
            }
        } else {
            int errorMessage = ProfileRepository.ERR_IMAGE.equals(state.getMessage())
                    ? R.string.profile_avatar_failed : R.string.profile_save_failed;
            Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
        }
        viewModel.consumeOperation();
    }

    private void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
