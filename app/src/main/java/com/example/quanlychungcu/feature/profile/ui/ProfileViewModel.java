package com.example.quanlychungcu.feature.profile.ui;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.feature.profile.data.ProfileRepository;

class ProfileViewModel extends ViewModel {
    enum Change { NAME, AVATAR }

    private final ProfileRepository repository;
    private final String uid;
    private final MutableLiveData<UiState<User>> profile = new MutableLiveData<>();
    private final MutableLiveData<UiState<Change>> operation = new MutableLiveData<>();

    ProfileViewModel(ProfileRepository repository, String uid) {
        this.repository = repository;
        this.uid = uid;
    }

    LiveData<UiState<User>> getProfile() {
        return profile;
    }

    LiveData<UiState<Change>> getOperation() {
        return operation;
    }

    void load() {
        if (profile.getValue() != null && profile.getValue().getStatus() == UiState.Status.LOADING) {
            return;
        }
        profile.setValue(UiState.loading());
        repository.load(uid, new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                profile.setValue(UiState.success(user));
            }

            @Override
            public void onError(String error) {
                profile.setValue(UiState.error(error));
            }
        });
    }

    void saveName(String name) {
        User user = startChange();
        if (user != null) {
            repository.saveName(uid, name, callback(user, Change.NAME));
        }
    }

    void saveAvatar(Context context, Uri uri) {
        User user = startChange();
        if (user != null) {
            repository.saveAvatar(uid, context, uri, callback(user, Change.AVATAR));
        }
    }

    void consumeOperation() {
        operation.setValue(null);
    }

    private User startChange() {
        UiState<User> state = profile.getValue();
        UiState<Change> saving = operation.getValue();
        if (state == null || state.getStatus() != UiState.Status.SUCCESS
                || (saving != null && saving.getStatus() == UiState.Status.LOADING)) {
            return null;
        }
        operation.setValue(UiState.loading());
        return state.getData();
    }

    private DataCallback<String> callback(User user, Change change) {
        return new DataCallback<String>() {
            @Override
            public void onSuccess(String value) {
                if (change == Change.NAME) {
                    user.setDisplayName(value);
                } else {
                    user.setAvatarUrl(value);
                }
                profile.setValue(UiState.success(user));
                operation.setValue(UiState.success(change));
            }

            @Override
            public void onError(String error) {
                operation.setValue(UiState.error(error));
            }
        };
    }

    static class Factory implements ViewModelProvider.Factory {
        private final ProfileRepository repository;
        private final String uid;

        Factory(ProfileRepository repository, String uid) {
            this.repository = repository;
            this.uid = uid;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(ProfileViewModel.class)) {
                return modelClass.cast(new ProfileViewModel(repository, uid));
            }
            throw new IllegalArgumentException("Không thể tạo ViewModel: " + modelClass.getName());
        }
    }
}
