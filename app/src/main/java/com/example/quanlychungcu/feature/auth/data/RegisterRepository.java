package com.example.quanlychungcu.feature.auth.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class RegisterRepository {
    public static final String ERR_EMAIL_EXISTS = "ERR_EMAIL_EXISTS";
    public static final String ERR_WEAK_PASSWORD = "ERR_WEAK_PASSWORD";
    public static final String ERR_INVALID_EMAIL = "ERR_INVALID_EMAIL";
    public static final String ERR_NETWORK = "ERR_NETWORK";
    public static final String ERR_PROFILE_FAILED = "ERR_PROFILE_FAILED";
    public static final String ERR_UNKNOWN = "ERR_UNKNOWN";

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    public RegisterRepository(FirebaseAuth auth, FirebaseFirestore db) {
        this.auth = auth;
        this.db = db;
    }

    public void register(String displayName, String email, String password,
                         DataCallback<String> callback) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        auth.createUserWithEmailAndPassword(normalizedEmail, password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        callback.onError(getAuthError(task.getException()));
                        return;
                    }

                    FirebaseUser firebaseUser = task.getResult().getUser();
                    if (firebaseUser == null) {
                        auth.signOut();
                        callback.onError(ERR_UNKNOWN);
                        return;
                    }
                    createProfile(firebaseUser, displayName.trim(), normalizedEmail, callback);
                });
    }

    private void createProfile(FirebaseUser firebaseUser, String displayName, String email,
                               DataCallback<String> callback) {
        String uid = firebaseUser.getUid();
        User user = new User();
        user.setDisplayName(displayName);
        user.setEmail(email);
        user.setRole(Role.RESIDENT);
        user.setStatus(UserStatus.PENDING);
        user.setApartmentId(null);
        user.setAvatarUrl(null);
        user.setCreatedAt(null);

        db.collection(FirestoreCollections.USERS).document(uid).set(user)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        auth.signOut();
                        callback.onSuccess(uid);
                    } else {
                        firebaseUser.delete().addOnCompleteListener(deleteTask -> {
                            auth.signOut();
                            callback.onError(ERR_PROFILE_FAILED);
                        });
                    }
                });
    }

    private String getAuthError(Exception exception) {
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return ERR_EMAIL_EXISTS;
        }
        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return ERR_WEAK_PASSWORD;
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return ERR_INVALID_EMAIL;
        }
        if (exception instanceof FirebaseNetworkException) {
            return ERR_NETWORK;
        }
        return ERR_UNKNOWN;
    }
}
