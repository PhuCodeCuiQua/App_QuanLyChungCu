package com.example.quanlychungcu.app;

import com.google.firebase.auth.FirebaseAuth;

public class SessionManager {
    private final FirebaseAuth auth;
    private String uid;
    private String role;
    private String status;
    private String apartmentId;
    private String displayName;

    private final android.content.SharedPreferences preferences;

    public SessionManager(FirebaseAuth auth, android.content.SharedPreferences preferences) {
        this.preferences = preferences;
        this.auth = auth;
        if (!isRemembered() && isSignedIn()) logout();
    }

    public boolean isRemembered() {
        return uidMatches(preferences.getString("rememberUid", null));
    }

    private boolean uidMatches(String saved) {
        return saved != null && saved.equals(auth.getUid());
    }

    public void remember(boolean enabled) {
        preferences.edit().putString("rememberUid", enabled ? auth.getUid() : null).apply();
    }

    public void setSession(
            String uid, String role, String status, String apartmentId, String displayName) {
        this.uid = uid;
        this.role = role;
        this.status = status;
        this.apartmentId = apartmentId;
        this.displayName = displayName;
    }

    public String getUid() {
        return uid;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }

    public String getApartmentId() {
        return apartmentId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean hasSession() {
        return uid != null;
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public void clear() {
        uid = null;
        role = null;
        status = null;
        apartmentId = null;
        displayName = null;
    }

    public void logout() {
        clear();
        remember(false);
        auth.signOut();
    }
}
