package com.example.quanlychungcu.feature.profile.data;

import android.content.Context;
import android.net.Uri;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.image.AppConfig;
import com.example.quanlychungcu.core.image.ImageCompressor;
import com.example.quanlychungcu.core.image.ImageUploader;
import com.example.quanlychungcu.core.model.FirestoreCollections;
import com.example.quanlychungcu.core.model.User;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.io.File;
import java.util.Collections;

public class ProfileRepository {
    public static final String ERR_LOAD = "ERR_LOAD";
    public static final String ERR_SAVE = "ERR_SAVE";
    public static final String ERR_IMAGE = "ERR_IMAGE";

    private final FirebaseFirestore firestore;
    private final ImageCompressor compressor = new ImageCompressor();
    private final ImageUploader uploader = new ImageUploader();

    public ProfileRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    public void load(String uid, DataCallback<User> callback) {
        firestore.collection(FirestoreCollections.USERS).document(uid).get(Source.SERVER)
                .addOnSuccessListener(snapshot -> {
                    User user;
                    try {
                        user = snapshot.toObject(User.class);
                    } catch (RuntimeException exception) {
                        callback.onError(ERR_LOAD);
                        return;
                    }
                    if (user == null) {
                        callback.onError(ERR_LOAD);
                    } else {
                        callback.onSuccess(user);
                    }
                })
                .addOnFailureListener(exception -> callback.onError(ERR_LOAD));
    }

    public void saveName(String uid, String name, DataCallback<String> callback) {
        update(uid, "displayName", name, callback);
    }

    public void saveAvatar(String uid, Context context, Uri uri, DataCallback<String> callback) {
        compressor.compress(context.getApplicationContext(), uri, new DataCallback<File>() {
            @Override
            public void onSuccess(File file) {
                uploadAvatar(uid, file, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(ERR_IMAGE);
            }
        });
    }

    private void uploadAvatar(String uid, File file, DataCallback<String> callback) {
        uploader.upload(file, AppConfig.FOLDER_AVATARS, new DataCallback<String>() {
            @Override
            public void onSuccess(String url) {
                file.delete();
                if (!url.startsWith("https://res.cloudinary.com/")) {
                    callback.onError(ERR_IMAGE);
                    return;
                }
                update(uid, "avatarUrl", url, callback);
            }

            @Override
            public void onError(String message) {
                file.delete();
                callback.onError(ERR_IMAGE);
            }
        });
    }

    private void update(String uid, String field, String value, DataCallback<String> callback) {
        firestore.collection(FirestoreCollections.USERS).document(uid)
                .update(Collections.singletonMap(field, value))
                .addOnSuccessListener(unused -> callback.onSuccess(value))
                .addOnFailureListener(exception -> callback.onError(ERR_SAVE));
    }
}
