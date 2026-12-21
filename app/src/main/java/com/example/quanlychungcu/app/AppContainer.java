package com.example.quanlychungcu.app;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.quanlychungcu.feature.auth.data.AuthRepository;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;

import com.example.quanlychungcu.feature.parking.data.ParkingRepository;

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

    public AppContainer(android.content.Context context) {
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        sessionManager = new SessionManager(auth, context.getSharedPreferences("session", 0));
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

    private com.example.quanlychungcu.feature.auth.data.RegisterRepository registerRepository;

    public synchronized com.example.quanlychungcu.feature.auth.data.RegisterRepository getRegisterRepository() {
        if (registerRepository == null) {
            registerRepository = new com.example.quanlychungcu.feature.auth.data.RegisterRepository(auth, firestore);
        }
        return registerRepository;
    }

    private com.example.quanlychungcu.feature.auth.data.SplashRepository splashRepository;

    public synchronized com.example.quanlychungcu.feature.auth.data.SplashRepository getSplashRepository() {
        if (splashRepository == null) {
            splashRepository = new com.example.quanlychungcu.feature.auth.data.SplashRepository(auth, firestore);
        }
        return splashRepository;
    }
    // ===== END auth =====

    // ===== BEGIN apartment =====
    private com.example.quanlychungcu.feature.apartment.data.ApartmentRepository apartmentRepository;

    public synchronized com.example.quanlychungcu.feature.apartment.data.ApartmentRepository getApartmentRepository() {
        if (apartmentRepository == null) {
            apartmentRepository = new com.example.quanlychungcu.feature.apartment.data.ApartmentRepository(firestore);
        }
        return apartmentRepository;
    }

    private com.example.quanlychungcu.feature.apartment.data.ResidentApprovalRepository residentApprovalRepository;

    public synchronized com.example.quanlychungcu.feature.apartment.data.ResidentApprovalRepository getResidentApprovalRepository() {
        if (residentApprovalRepository == null) {
            residentApprovalRepository = new com.example.quanlychungcu.feature.apartment.data.ResidentApprovalRepository(firestore);
        }
        return residentApprovalRepository;
    }
    // ===== END apartment =====

    // ===== BEGIN profile =====
    private com.example.quanlychungcu.feature.profile.data.ProfileRepository profileRepository;

    public synchronized com.example.quanlychungcu.feature.profile.data.ProfileRepository getProfileRepository() {
        if (profileRepository == null) {
            profileRepository = new com.example.quanlychungcu.feature.profile.data.ProfileRepository(firestore);
        }
        return profileRepository;
    }
    // ===== END profile =====

    // ===== BEGIN announcement =====
    private com.example.quanlychungcu.feature.announcement.data.AnnouncementRepository announcementRepository;

    public synchronized com.example.quanlychungcu.feature.announcement.data.AnnouncementRepository getAnnouncementRepository(
            android.content.Context context) {
        if (announcementRepository == null) {
            announcementRepository = new com.example.quanlychungcu.feature.announcement.data.AnnouncementRepository(
                    firestore, context);
        }
        return announcementRepository;
    }
    // ===== END announcement =====

    // ===== BEGIN invoice =====
    private InvoiceRepository invoiceRepository;

    public synchronized InvoiceRepository getInvoiceRepository() {
        if (invoiceRepository == null) {
            invoiceRepository = new InvoiceRepository(firestore, auth);
        }
        return invoiceRepository;
    }
    // ===== END invoice =====

    // ===== BEGIN parking =====
    private ParkingRepository parkingRepository;

    public synchronized ParkingRepository getParkingRepository() {
        if (parkingRepository == null) {
            parkingRepository = new ParkingRepository(firestore);
        }
        return parkingRepository;
    }
    // ===== END parking =====

    // ===== BEGIN ticket =====
    private com.example.quanlychungcu.feature.ticket.data.TicketRepository ticketRepository;

    public synchronized com.example.quanlychungcu.feature.ticket.data.TicketRepository getTicketRepository() {
        if (ticketRepository == null) {
            ticketRepository = new com.example.quanlychungcu.feature.ticket.data.TicketRepository(firestore);
        }
        return ticketRepository;
    }
    // ===== END ticket =====

    // ===== BEGIN survey =====
    public com.example.quanlychungcu.feature.survey.data.SurveyRepository getSurveyRepository() {
        return new com.example.quanlychungcu.feature.survey.data.SurveyRepository(firestore);
    }
    // ===== END survey =====

    // ===== BEGIN rating =====
    public com.example.quanlychungcu.feature.rating.data.RatingRepository getRatingRepository() {
        return new com.example.quanlychungcu.feature.rating.data.RatingRepository(firestore);
    }
    // ===== END rating =====

    // ===== BEGIN chat =====
    public com.example.quanlychungcu.feature.chat.data.ChatRepository getChatRepository() {
        return new com.example.quanlychungcu.feature.chat.data.ChatRepository(firestore);
    }
    // ===== END chat =====

    // ===== BEGIN hotline =====
    public com.example.quanlychungcu.feature.hotline.data.HotlineRepository getHotlineRepository() {
        return new com.example.quanlychungcu.feature.hotline.data.HotlineRepository(firestore);
    }
    // ===== END hotline =====

    public com.example.quanlychungcu.feature.visits.data.VisitRepository getVisitRepository() {
        return new com.example.quanlychungcu.feature.visits.data.VisitRepository(firestore);
    }

    public com.example.quanlychungcu.feature.members.data.MemberRepository getMemberRepository() {
        return new com.example.quanlychungcu.feature.members.data.MemberRepository(firestore);
    }
}
