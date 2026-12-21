package com.example.quanlychungcu.feature.chat.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.chat.data.ChatRepository;
import com.example.quanlychungcu.feature.chat.model.Chat;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.List;

final class ChatViewModel extends ViewModel {
    final ChatRepository repo;
    final boolean admin;
    final String uid;
    final MutableLiveData<UiState<List<Chat>>> rooms = new MutableLiveData<>();
    final MutableLiveData<UiState<List<Chat.Message>>> messages = new MutableLiveData<>();
    final MutableLiveData<UiState<Void>> sending = new MutableLiveData<>();
    Chat room;
    byte[] image;
    int limit = 30;
    private ListenerRegistration listener;

    ChatViewModel(ChatRepository repo, String uid, boolean admin) {
        this.repo = repo;
        this.uid = uid;
        this.admin = admin;
    }

    private <T> DataCallback<T> callback(MutableLiveData<UiState<T>> state) {
        state.setValue(UiState.loading());
        return new DataCallback<T>() {
            public void onSuccess(T data) { state.setValue(UiState.success(data)); }
            public void onError(String message) { state.setValue(UiState.error(message)); }
        };
    }

    void listen() {
        stop();
        listener = room == null ? repo.inbox(true, uid, callback(rooms))
                : repo.history(room.id, limit, callback(messages));
    }

    void stop() {
        if (listener != null) listener.remove();
        listener = null;
    }

    void send(String text) {
        if (room == null || (image == null && text.isEmpty()) || text.length() > 2000) return;
        repo.send(room, uid, admin, text, image, callback(sending));
    }

    @Override protected void onCleared() { stop(); }
}
