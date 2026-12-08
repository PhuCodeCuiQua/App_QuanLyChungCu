package com.example.quanlychungcu.app;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.quanlychungcu.feature.auth.data.AuthRepository;

public class AppContainer {
    /*
     * Mẫu Repository lazy: field private và getter synchronized
     * public synchronized XRepository getXRepository() {
     *     if (x == null) x = new XRepository(firestore);
     *     return x;
     * }
     * Đặt getter trong khối của feature tương ứng.
     */
    private final FirebaseAuth auth;
    private final FirebaseFirestore firestore;
    private final SessionManager sessionManager;

    public AppContainer() {
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        sessionManager = new SessionManager(auth);
    }

    public FirebaseAuth getAuth() {
        return auth;
    }

    public FirebaseFirestore getFirestore() {
        return firestore;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    // ===== BEGIN auth =====
    private AuthRepository authRepository;

    public synchronized AuthRepository getAuthRepository() {
        if (authRepository == null) {
            authRepository = new AuthRepository(auth);
        }
        return authRepository;
    }
    // ===== END auth =====

    // ===== BEGIN apartment =====
    // ===== END apartment =====

    // ===== BEGIN profile =====
    // ===== END profile =====

    // ===== BEGIN announcement =====
    // ===== END announcement =====

    // ===== BEGIN invoice =====
    // ===== END invoice =====

    // ===== BEGIN ticket =====
    // ===== END ticket =====
}
