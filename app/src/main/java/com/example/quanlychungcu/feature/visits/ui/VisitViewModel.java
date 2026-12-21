package com.example.quanlychungcu.feature.visits.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.feature.visits.data.VisitRepository;
import com.example.quanlychungcu.feature.visits.model.Visit;

import java.util.*;

final class VisitViewModel extends ViewModel {
    private final VisitRepository repo;
    private final String uid, apt;
    private final boolean admin;
    final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    List<Visit> visits = Collections.emptyList();
    Visit scanned, draft;
    String filter = "";
    boolean failed, missing;

    VisitViewModel(VisitRepository repo, String uid, String apt, boolean admin) {
        this.repo = repo;
        this.uid = uid;
        this.apt = apt;
        this.admin = admin;
    }

    private void begin() {
        failed = false;
        missing = false;
        busy.setValue(true);
    }

    private void fail(Exception e) {
        failed = true;
        busy.setValue(false);
    }

    void reload() {
        begin();
        repo.list(uid, apt, admin)
                .addOnSuccessListener(
                        data -> {
                            visits = data;
                            busy.setValue(false);
                        })
                .addOnFailureListener(this::fail);
    }

    void lookup(String code) {
        begin();
        repo.lookup(code)
                .addOnSuccessListener(
                        v -> {
                            scanned = v;
                            missing = v == null;
                            busy.setValue(false);
                        })
                .addOnFailureListener(this::fail);
    }

    void submit(Visit v) {
        v.createdBy = uid;
        v.apartmentId = apt;
        draft = v;
        begin();
        repo.create(v)
                .addOnSuccessListener(
                        x -> {
                            draft = null;
                            reload();
                        })
                .addOnFailureListener(this::fail);
    }

    void change(Visit v, String state) {
        begin();
        repo.change(v.id, state)
                .addOnSuccessListener(x -> reload())
                .addOnFailureListener(this::fail);
    }
}
