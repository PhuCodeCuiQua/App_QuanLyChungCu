package com.example.quanlychungcu.feature.auth.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.auth.data.AuthRepository;

public class LoginViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final MutableLiveData<UiState<String>> loginState = new MutableLiveData<>();

    public LoginViewModel(AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public LiveData<UiState<String>> getLoginState() {
        return loginState;
    }

    public void login(String email, String password) {
        UiState<String> currentState = loginState.getValue();
        if (currentState != null && currentState.getStatus() == UiState.Status.LOADING) {
            return;
        }

        loginState.setValue(UiState.loading());
        authRepository.signIn(email, password, new DataCallback<String>() {
            @Override
            public void onSuccess(String uid) {
                loginState.setValue(UiState.success(uid));
            }

            @Override
            public void onError(String errorCode) {
                loginState.setValue(UiState.error(errorCode));
            }
        });
    }

    public void consumeState() {
        loginState.setValue(null);
    }

    public static class Factory implements ViewModelProvider.Factory {
        private final AuthRepository authRepository;

        public Factory(AuthRepository authRepository) {
            this.authRepository = authRepository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(LoginViewModel.class)) {
                return modelClass.cast(new LoginViewModel(authRepository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
