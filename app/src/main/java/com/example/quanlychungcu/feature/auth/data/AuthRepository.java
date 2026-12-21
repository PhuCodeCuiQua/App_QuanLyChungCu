package com.example.quanlychungcu.feature.auth.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

public class AuthRepository {
    public com.google.android.gms.tasks.Task<Void> changePassword(String current, String next) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            return com.google.android.gms.tasks.Tasks.forException(new IllegalStateException());
        }
        return user.reauthenticate(com.google.firebase.auth.EmailAuthProvider
                .getCredential(user.getEmail(), current)).onSuccessTask(unused -> user.updatePassword(next));
    }

    public static final String ERR_INVALID_CREDENTIALS = "ERR_INVALID_CREDENTIALS";
    public static final String ERR_NETWORK = "ERR_NETWORK";
    public static final String ERR_TOO_MANY_REQUESTS = "ERR_TOO_MANY_REQUESTS";
    public static final String ERR_UNKNOWN = "ERR_UNKNOWN";

    private final FirebaseAuth auth;

    public AuthRepository(FirebaseAuth auth) {
        this.auth = auth;
    }

    public void sendPasswordResetEmail(String email, DataCallback<Void> callback) {
        auth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            Exception exception = task.getException();
            if (task.isSuccessful() || exception instanceof FirebaseAuthInvalidUserException) {
                callback.onSuccess(null);
            } else if (exception instanceof FirebaseNetworkException) {
                callback.onError(ERR_NETWORK);
            } else if (exception instanceof FirebaseTooManyRequestsException) {
                callback.onError(ERR_TOO_MANY_REQUESTS);
            } else {
                callback.onError(ERR_UNKNOWN);
            }
        });
    }

    public void signIn(String email, String password, DataCallback<String> callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = task.getResult().getUser();
                        if (user != null) {
                            callback.onSuccess(user.getUid());
                        } else {
                            callback.onError(ERR_UNKNOWN);
                        }
                        return;
                    }

                    Exception exception = task.getException();
                    if (exception instanceof FirebaseAuthInvalidCredentialsException
                            || exception instanceof FirebaseAuthInvalidUserException) {
                        callback.onError(ERR_INVALID_CREDENTIALS);
                    } else if (exception instanceof FirebaseNetworkException) {
                        callback.onError(ERR_NETWORK);
                    } else if (exception instanceof FirebaseTooManyRequestsException) {
                        callback.onError(ERR_TOO_MANY_REQUESTS);
                    } else {
                        callback.onError(ERR_UNKNOWN);
                    }
                });
    }
}
