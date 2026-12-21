package com.example.quanlychungcu.core.common;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.example.quanlychungcu.R;

import java.util.HashMap;
import java.util.Map;

public final class Routes {
    public static final String LOGIN = "LOGIN";
    public static final String REGISTER = "REGISTER";
    public static final String SPLASH = "SPLASH";
    public static final String ADMIN_HOME = "ADMIN_HOME";
    public static final String RESIDENT_HOME = "RESIDENT_HOME";
    public static final String APARTMENTS = "APARTMENTS";
    public static final String RESIDENT_APPROVAL = "RESIDENT_APPROVAL";
    public static final String MY_APARTMENT = "MY_APARTMENT";
    public static final String PROFILE = "PROFILE";
    public static final String ANNOUNCEMENT_MANAGE = "ANNOUNCEMENT_MANAGE";
    public static final String ANNOUNCEMENT_LIST = "ANNOUNCEMENT_LIST";
    public static final String INVOICE_ADMIN = "INVOICE_ADMIN";
    public static final String INVOICE_RESIDENT = "INVOICE_RESIDENT";
    public static final String DASHBOARD = "DASHBOARD";
    public static final String TICKET_ADMIN = "TICKET_ADMIN";
    public static final String NOTIFICATIONS = "NOTIFICATIONS";
    public static final String AMENITIES = "AMENITIES";
    public static final String RESIDENT_CARDS = "RESIDENT_CARDS";
    public static final String HOTLINE = "HOTLINE";
    public static final String MEMBERS = "MEMBERS";
    public static final String VISITS = "VISITS";
    public static final String CHAT = "CHAT";
    public static final String RATINGS = "RATINGS";
    public static final String SURVEYS = "SURVEYS";
    public static final String MOVING = "MOVING";
    public static final String PARKING = "PARKING";
    public static final String TICKET_LIST = "TICKET_LIST";
    public static final String TICKET_CREATE = "TICKET_CREATE";

    private static final Map<String, String> ROUTES = new HashMap<>();

    static {
        ROUTES.put(LOGIN, "com.example.quanlychungcu.feature.auth.ui.LoginActivity");
        ROUTES.put(REGISTER, "com.example.quanlychungcu.feature.auth.ui.RegisterActivity");
        ROUTES.put(SPLASH, "com.example.quanlychungcu.feature.auth.ui.SplashActivity");
        ROUTES.put(ADMIN_HOME, "com.example.quanlychungcu.feature.home.ui.AdminHomeActivity");
        ROUTES.put(RESIDENT_HOME, "com.example.quanlychungcu.feature.home.ui.ResidentHomeActivity");
        ROUTES.put(APARTMENTS, "com.example.quanlychungcu.feature.apartment.ui.ApartmentListActivity");
        ROUTES.put(RESIDENT_APPROVAL, "com.example.quanlychungcu.feature.apartment.ui.ResidentApprovalActivity");
        ROUTES.put(MY_APARTMENT, "com.example.quanlychungcu.feature.apartment.ui.MyApartmentActivity");
        ROUTES.put(PROFILE, "com.example.quanlychungcu.feature.profile.ui.ProfileActivity");
        ROUTES.put(ANNOUNCEMENT_MANAGE, "com.example.quanlychungcu.feature.announcement.ui.AnnouncementAdminListActivity");
        ROUTES.put(ANNOUNCEMENT_LIST, "com.example.quanlychungcu.feature.announcement.ui.AnnouncementListActivity");
        ROUTES.put(INVOICE_ADMIN, "com.example.quanlychungcu.feature.invoice.ui.InvoiceAdminListActivity");
        ROUTES.put(INVOICE_RESIDENT, "com.example.quanlychungcu.feature.invoice.ui.InvoiceResidentListActivity");
        ROUTES.put(DASHBOARD, "com.example.quanlychungcu.feature.invoice.ui.DashboardActivity");
        ROUTES.put(TICKET_ADMIN, "com.example.quanlychungcu.feature.ticket.ui.TicketAdminListActivity");
        ROUTES.put(NOTIFICATIONS, "com.example.quanlychungcu.feature.notifications.ui.ResidentNotificationsActivity");
        ROUTES.put(AMENITIES, "com.example.quanlychungcu.feature.amenities.ui.AmenityActivity");
        ROUTES.put(RESIDENT_CARDS, "com.example.quanlychungcu.feature.cards.ui.CardRequestActivity");
        ROUTES.put(HOTLINE, "com.example.quanlychungcu.feature.hotline.ui.HotlineActivity");
        ROUTES.put(MEMBERS, "com.example.quanlychungcu.feature.members.ui.MemberActivity");
        ROUTES.put(VISITS, "com.example.quanlychungcu.feature.visits.ui.VisitActivity");
        ROUTES.put(CHAT, "com.example.quanlychungcu.feature.chat.ui.ChatActivity");
        ROUTES.put(RATINGS, "com.example.quanlychungcu.feature.rating.ui.RatingActivity");
        ROUTES.put(SURVEYS, "com.example.quanlychungcu.feature.survey.ui.SurveyActivity");
        ROUTES.put(MOVING, "com.example.quanlychungcu.feature.moving.ui.MoveActivity");
        ROUTES.put(PARKING, "com.example.quanlychungcu.feature.parking.ui.ParkingActivity");
        ROUTES.put(TICKET_LIST, "com.example.quanlychungcu.feature.ticket.ui.TicketListActivity");
        ROUTES.put(TICKET_CREATE, "com.example.quanlychungcu.feature.ticket.ui.TicketCreateActivity");
    }

    private Routes() {
    }

    public static Intent getIntent(Context context, String key) {
        String className = ROUTES.get(key);
        if (className == null) {
            return null;
        }

        try {
            return new Intent(context, Class.forName(className));
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    public static boolean open(Context context, String key) {
        return open(context, key, null);
    }

    public static boolean open(Context context, String key, Bundle extras) {
        Intent intent = getIntent(context, key);
        if (intent == null) {
            Toast.makeText(context, R.string.common_feature_unavailable, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (extras != null) {
            intent.putExtras(extras);
        }
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
        return true;
    }
}
