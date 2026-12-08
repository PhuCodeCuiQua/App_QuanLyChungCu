package com.example.quanlychungcu.feature.auth.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.feature.auth.data.SplashRepository;

public class SplashViewModel extends ViewModel {
    public static final String ERR_PENDING = "ERR_PENDING";
    public static final String ERR_LOCKED = "ERR_LOCKED";

    private final SplashRepository repository;
    private final SessionManager sessionManager;
    private final MutableLiveData<UiState<String>> state = new MutableLiveData<>();

    public SplashViewModel(SplashRepository repository, SessionManager sessionManager) {
        this.repository = repository;
        this.sessionManager = sessionManager;
    }

    public LiveData<UiState<String>> getState() {
        return state;
    }

    public void checkSession() {
        if (state.getValue() != null) {
            return;
        }
        sessionManager.clear();
        String uid = repository.getSignedInUid();
        if (uid == null) {
            state.setValue(UiState.success(Routes.LOGIN));
            return;
        }

        state.setValue(UiState.loading());
        repository.loadProfile(uid, new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                routeByProfile(uid, user);
            }

            @Override
            public void onError(String errorCode) {
                returnToLogin(uid, errorCode);
            }
        });
    }

    private void routeByProfile(String uid, User user) {
        if (!uid.equals(repository.getSignedInUid())) {
            state.setValue(UiState.success(Routes.LOGIN));
            return;
        }
        String status = user.getStatus();
        if (UserStatus.PENDING.equals(status)) {
            returnToLogin(uid, ERR_PENDING);
            return;
        }
        if (UserStatus.LOCKED.equals(status)) {
            returnToLogin(uid, ERR_LOCKED);
            return;
        }

        String role = user.getRole();
        String route;
        if (!UserStatus.ACTIVE.equals(status)) {
            returnToLogin(uid, SplashRepository.ERR_PROFILE);
            return;
        } else if (Role.ADMIN.equals(role)) {
            route = Routes.ADMIN_HOME;
        } else if (Role.RESIDENT.equals(role)) {
            route = Routes.RESIDENT_HOME;
        } else {
            returnToLogin(uid, SplashRepository.ERR_PROFILE);
            return;
        }
        sessionManager.setSession(uid, role, status, user.getApartmentId(), user.getDisplayName());
        state.setValue(UiState.success(route));
    }

    public void logout() {
        sessionManager.logout();
    }

    private void returnToLogin(String uid, String errorCode) {
        if (uid.equals(repository.getSignedInUid())) {
            logout();
        }
        state.setValue(UiState.error(errorCode));
    }

    public static class Factory implements ViewModelProvider.Factory {
        private final SplashRepository repository;
        private final SessionManager sessionManager;

        public Factory(SplashRepository repository, SessionManager sessionManager) {
            this.repository = repository;
            this.sessionManager = sessionManager;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(SplashViewModel.class)) {
                return modelClass.cast(new SplashViewModel(repository, sessionManager));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
