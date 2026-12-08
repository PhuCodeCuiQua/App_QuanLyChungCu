package com.example.quanlychungcu.feature.auth.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

public class SplashRepository {
    public static final String ERR_PROFILE = "ERR_PROFILE";
    public static final String ERR_LOAD_PROFILE = "ERR_LOAD_PROFILE";

    private final FirebaseAuth auth;
    private final FirebaseFirestore firestore;

    public SplashRepository(FirebaseAuth auth, FirebaseFirestore firestore) {
        this.auth = auth;
        this.firestore = firestore;
    }

    public String getSignedInUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    public void loadProfile(String uid, DataCallback<User> callback) {
        firestore.collection(FirestoreCollections.USERS).document(uid).get(Source.SERVER)
                .addOnSuccessListener(snapshot -> {
                    User user;
                    try {
                        user = snapshot.toObject(User.class);
                    } catch (RuntimeException exception) {
                        callback.onError(ERR_PROFILE);
                        return;
                    }
                    if (user == null) {
                        callback.onError(ERR_PROFILE);
                        return;
                    }
                    callback.onSuccess(user);
                })
                .addOnFailureListener(exception -> callback.onError(ERR_LOAD_PROFILE));
    }
}
