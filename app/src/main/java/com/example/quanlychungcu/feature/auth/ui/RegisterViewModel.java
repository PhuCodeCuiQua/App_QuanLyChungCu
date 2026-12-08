package com.example.quanlychungcu.feature.auth.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.auth.data.RegisterRepository;

public class RegisterViewModel extends ViewModel {
    private final RegisterRepository registerRepository;
    private final MutableLiveData<UiState<String>> registerState = new MutableLiveData<>();

    public RegisterViewModel(RegisterRepository registerRepository) {
        this.registerRepository = registerRepository;
    }

    public LiveData<UiState<String>> getRegisterState() {
        return registerState;
    }

    public void register(String displayName, String email, String password) {
        UiState<String> currentState = registerState.getValue();
        if (currentState != null && currentState.getStatus() == UiState.Status.LOADING) {
            return;
        }

        registerState.setValue(UiState.loading());
        registerRepository.register(displayName, email, password, new DataCallback<String>() {
            @Override
            public void onSuccess(String uid) {
                registerState.setValue(UiState.success(uid));
            }

            @Override
            public void onError(String errorCode) {
                registerState.setValue(UiState.error(errorCode));
            }
        });
    }

    public void consumeState() {
        registerState.setValue(null);
    }

    public static class Factory implements ViewModelProvider.Factory {
        private final RegisterRepository registerRepository;

        public Factory(RegisterRepository registerRepository) {
            this.registerRepository = registerRepository;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(RegisterViewModel.class)) {
                return modelClass.cast(new RegisterViewModel(registerRepository));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
