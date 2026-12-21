package com.example.quanlychungcu.feature.hotline.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.hotline.data.HotlineRepository;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.Map;

final class HotlineViewModel extends ViewModel {
    final MutableLiveData<UiState<Map<String, String>>> contacts = new MutableLiveData<>();
    final MutableLiveData<UiState<Void>> write = new MutableLiveData<>();
    private final HotlineRepository repo;
    private ListenerRegistration listener;

    HotlineViewModel(HotlineRepository repo) { this.repo = repo; }

    void listen() {
        stop();
        contacts.setValue(UiState.loading());
        listener = repo.listen(new DataCallback<Map<String, String>>() {
            public void onSuccess(Map<String, String> data) { contacts.setValue(UiState.success(data)); }
            public void onError(String error) { contacts.setValue(UiState.error(error)); }
        });
    }

    void save(String key, String phone) {
        write.setValue(UiState.loading());
        repo.save(key, phone, new DataCallback<Void>() {
            public void onSuccess(Void data) { write.setValue(UiState.success(null)); }
            public void onError(String error) { write.setValue(UiState.error(error)); }
        });
    }

    void stop() {
        if (listener != null) listener.remove();
        listener = null;
    }

    @Override protected void onCleared() { stop(); }
}
