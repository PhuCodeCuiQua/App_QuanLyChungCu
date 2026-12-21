package com.example.quanlychungcu.feature.members.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.feature.members.data.MemberRepository;
import com.example.quanlychungcu.feature.members.model.Member;
import com.google.android.gms.tasks.Task;

import java.util.*;

final class MemberViewModel extends ViewModel {
    final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    final MemberRepository repo;
    List<String> apartments = Collections.emptyList();
    List<Member> members = Collections.emptyList();
    Map<String, String> people = Collections.emptyMap();
    String apt, head, error;
    boolean ready;

    MemberViewModel(MemberRepository repo) {
        this.repo = repo;
    }

    void load(String id, boolean admin) {
        apt = id;
        busy.setValue(true);
        members = Collections.emptyList();
        ready = false;
        error = null;
        if (admin && id == null) {
            repo.apartments()
                    .addOnSuccessListener(ids -> apartments = ids)
                    .addOnFailureListener(this::fail)
                    .addOnCompleteListener(t -> busy.setValue(false));
            return;
        }
        Task<String> owner =
                admin
                        ? repo.candidates(id)
                                .onSuccessTask(
                                        map -> {
                                            people = map;
                                            return repo.head(id);
                                        })
                        : repo.head(id);
        owner.onSuccessTask(
                        uid -> {
                            head = uid;
                            return repo.members(id);
                        })
                .addOnSuccessListener(
                        data -> {
                            members = data;
                            ready = true;
                        })
                .addOnFailureListener(this::fail)
                .addOnCompleteListener(t -> busy.setValue(false));
    }

    void save(Task<Void> task, boolean admin) {
        busy.setValue(true);
        task.addOnSuccessListener(v -> load(apt, admin))
                .addOnFailureListener(
                        e -> {
                            fail(e);
                            busy.setValue(false);
                        });
    }

    private void fail(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null) cause = cause.getCause();
        error = cause.getMessage() == null ? "ERROR" : cause.getMessage();
    }
}
