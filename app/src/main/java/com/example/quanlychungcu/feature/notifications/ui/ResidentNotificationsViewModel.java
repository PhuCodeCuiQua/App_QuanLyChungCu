package com.example.quanlychungcu.feature.notifications.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository.Entry;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository.Kind;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ResidentNotificationsViewModel extends ViewModel {
    final MutableLiveData<List<Entry>> rows = new MutableLiveData<>();
    final MutableLiveData<Boolean> error = new MutableLiveData<>(false);
    final MutableLiveData<Boolean> loading = new MutableLiveData<>(true);
    private final ResidentNotificationRepository repository;
    private final String uid;
    private final String apartment;
    private final Map<Kind, List<Entry>> sources = new EnumMap<>(Kind.class);
    private final Set<Kind> failed = EnumSet.noneOf(Kind.class);
    private final Set<Kind> received = EnumSet.noneOf(Kind.class);
    private List<ListenerRegistration> registrations = new ArrayList<>();
    private int generation;

    ResidentNotificationsViewModel(ResidentNotificationRepository repository, String uid, String apartment) {
        this.repository = repository;
        this.uid = uid;
        this.apartment = apartment;
    }

    void start() {
        if (!registrations.isEmpty()) return;
        int version = ++generation;
        received.clear();
        failed.clear();
        loading.setValue(true);
        registrations = repository.listen(uid, apartment, new ResidentNotificationRepository.Listener() {
            @Override public void onItems(Kind kind, List<Entry> items) {
                if (generation != version) return;
                sources.put(kind, items);
                failed.remove(kind);
                publish(kind);
            }

            @Override public void onError(Kind kind) {
                if (generation != version) return;
                sources.remove(kind);
                failed.add(kind);
                publish(kind);
            }
        });
    }

    private void publish(Kind kind) {
        received.add(kind);
        List<Entry> all = new ArrayList<>();
        for (List<Entry> items : sources.values()) all.addAll(items);
        all.sort(Comparator.comparing((Entry item) -> item.time).reversed());
        rows.setValue(all);
        error.setValue(!failed.isEmpty());
        loading.setValue(received.size() < (apartment == null || apartment.isEmpty() ? 2 : 7));
    }

    void stop() {
        generation++;
        for (ListenerRegistration registration : registrations) registration.remove();
        registrations.clear();
    }

    @Override protected void onCleared() { stop(); }
}
