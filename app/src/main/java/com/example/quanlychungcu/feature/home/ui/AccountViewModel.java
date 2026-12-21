package com.example.quanlychungcu.feature.home.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.User;
import com.google.android.gms.tasks.Task;

public class AccountViewModel extends ViewModel {
    final MutableLiveData<User> profile = new MutableLiveData<>();
    final MutableLiveData<Apartment> apartment = new MutableLiveData<>();
    final MutableLiveData<Boolean> head = new MutableLiveData<>();
    final MutableLiveData<Integer> error = new MutableLiveData<>();
    Task<Void> changing;
    private int revision;

    void load(AppContainer app, String uid, boolean resident) {
        int request = ++revision;
        app.getProfileRepository()
                .load(
                        uid,
                        new DataCallback<User>() {
                            public void onSuccess(User user) {
                                if (request == revision) profile.setValue(user);
                            }

                            public void onError(String message) {
                                if (request == revision)
                                    error.setValue(R.string.profile_load_failed);
                            }
                        });
        if (!resident) return;
        head.setValue(false);
        app.getApartmentRepository()
                .getForResident(
                        uid,
                        new DataCallback<Apartment>() {
                            public void onSuccess(Apartment unit) {
                                if (request != revision) return;
                                apartment.setValue(unit);
                                if (unit != null)
                                    app.getMemberRepository()
                                            .head(unit.getId())
                                            .addOnSuccessListener(
                                                    id -> {
                                                        if (request == revision)
                                                            head.setValue(uid.equals(id));
                                                    });
                            }

                            public void onError(String message) {
                                if (request == revision)
                                    error.setValue(R.string.account_unit_error);
                            }
                        });
    }

    static int validate(String old, String next, String confirmation) {
        if (old.isEmpty() || next.length() < 6) return R.string.account_short;
        if (!next.equals(confirmation)) return R.string.account_mismatch;
        return old.equals(next) ? R.string.account_same : 0;
    }

    Task<Void> change(AppContainer app, String old, String next) {
        if (changing == null || changing.isComplete()) {
            changing = app.getAuthRepository().changePassword(old, next);
        }
        return changing;
    }
}
