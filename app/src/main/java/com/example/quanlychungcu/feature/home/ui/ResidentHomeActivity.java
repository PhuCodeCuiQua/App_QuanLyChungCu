package com.example.quanlychungcu.feature.home.ui;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.model.Announcement;
import com.example.quanlychungcu.feature.announcement.ui.AnnouncementDetailActivity;
import com.example.quanlychungcu.feature.announcement.ui.NewsSearch;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.model.Role;

import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository.Entry;
import com.example.quanlychungcu.feature.notifications.data.ResidentNotificationRepository.Kind;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ResidentHomeActivity extends HomeActivity {
    private final Map<Kind, List<Entry>> notifications = new EnumMap<>(Kind.class);
    private List<ListenerRegistration> notificationListeners = Collections.emptyList();

    @Override
    protected void onStart() {
        super.onStart();
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        if (isFinishing() || !session.isSignedIn() || !session.hasSession()
                || !Role.RESIDENT.equals(session.getRole()) || !UserStatus.ACTIVE.equals(session.getStatus())) {
            return;
        }

        loadNews();
        String uid = session.getUid();
        notificationListeners = new ResidentNotificationRepository(app.getFirestore())
                .listen(uid, session.getApartmentId(), new ResidentNotificationRepository.Listener() {
                    @Override public void onItems(Kind kind, List<Entry> items) {
                        notifications.put(kind, items);
                        showUnreadCount(uid);
                    }

                    @Override public void onError(Kind kind) {
                        notifications.remove(kind);
                        showUnreadCount(uid);
                    }
                });
    }

    private void loadNews() {
        android.widget.LinearLayout cards = findViewById(R.id.newsCards);
        ChungCuApp.from(this).getAnnouncementRepository(this).getHighlights(
                new com.example.quanlychungcu.core.common.DataCallback<java.util.List<Announcement>>() {
                    public void onSuccess(java.util.List<Announcement> items) {
                        if (isDestroyed() || isFinishing()) return;
                        cards.removeAllViews();
                        for (Announcement item : items) {
                            android.view.View card = getLayoutInflater().inflate(R.layout.item_news_card, cards, false);
                            ((android.widget.TextView) card.findViewById(R.id.newsHeading)).setText(NewsSearch.heading(item));
                            ((android.widget.TextView) card.findViewById(R.id.newsExcerpt)).setText(item.getBody());
                            card.setOnClickListener(v -> startActivity(new android.content.Intent(
                                    ResidentHomeActivity.this, AnnouncementDetailActivity.class)
                                    .putExtra(IntentKeys.EXTRA_ANNOUNCEMENT_ID, item.getId())));
                            cards.addView(card);
                        }
                        findViewById(R.id.newsStrip).setVisibility(items.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
                    }

                    public void onError(String message) {
                        findViewById(R.id.newsStrip).setVisibility(android.view.View.GONE);
                    }
                });
    }

    @Override
    protected void onStop() {
        for (ListenerRegistration listener : notificationListeners) listener.remove();
        notificationListeners = Collections.emptyList();
        notifications.clear();
        super.onStop();
    }

    private void showUnreadCount(String uid) {
        Set<String> read = getSharedPreferences(ResidentNotificationRepository.PREFERENCES, MODE_PRIVATE)
                .getStringSet(ResidentNotificationRepository.readKey(uid), Collections.emptySet());
        int unread = 0;
        for (List<Entry> source : notifications.values()) {
            for (Entry entry : source) if (!read.contains(entry.key)) unread++;
        }
        MaterialButton button = findViewById(R.id.btnHomeNotifications);
        button.setText(unread == 0 ? getString(R.string.notification_title)
                : getString(R.string.notification_home_unread, unread));
    }


    @Override
    protected int getHomeLayout() {
        return R.layout.activity_home_resident;
    }

    @Override
    protected String getRequiredRole() {
        return Role.RESIDENT;
    }

    @Override
    protected void setupMenu() {
        bindRoute(R.id.btnHomeFeaturedRoom, Routes.AMENITIES);
        bindWalkIn(R.id.btnHomeFeaturedPool, R.string.amenity_pool);
        bindWalkIn(R.id.btnHomePoolInfo, R.string.amenity_pool);
        bindWalkIn(R.id.btnHomeGymInfo, R.string.amenity_gym);
        bindRoute(R.id.btnHomeNotifications, Routes.NOTIFICATIONS);
        bindRoute(R.id.btnHomeAmenity, Routes.AMENITIES);
        bindRoute(R.id.btnHomeCardRequest, Routes.RESIDENT_CARDS);
        bindRoute(R.id.btnHomeMove, Routes.MOVING);
        bindRoute(R.id.btnHomeParking, Routes.PARKING);
        bindRoute(R.id.btnHomeMyApartment, Routes.MY_APARTMENT);
        bindRoute(R.id.btnHomeAnnouncementList, Routes.ANNOUNCEMENT_LIST);
        bindRoute(R.id.btnHomeInvoiceResident, Routes.INVOICE_RESIDENT);
        bindRoute(R.id.btnHomeTicketList, Routes.TICKET_LIST);
        bindRoute(R.id.btnHomeTicketCreate, Routes.TICKET_CREATE);
        bindRoute(R.id.btnHomeProfile, Routes.PROFILE);
    }
}
