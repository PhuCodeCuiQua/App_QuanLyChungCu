package com.example.quanlychungcu.feature.chat.ui;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.TextView;
import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.feature.chat.data.ChatRepository;
import com.example.quanlychungcu.feature.chat.model.Chat;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.Collections;
import java.util.List;

public final class ChatAlerts {
    private static final String CHANNEL = "chat";
    private static String visible;
    private final TextView button;
    private final String uid;
    private final boolean admin;
    private final ListenerRegistration subscription;
    private List<Chat> rooms = Collections.emptyList();

    public ChatAlerts(TextView button, ChatRepository repository, SessionManager session) {
        this.button = button;
        uid = session.getUid();
        admin = Role.ADMIN.equals(session.getRole());
        Context context = button.getContext();
        context.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, context.getString(R.string.chat_title), NotificationManager.IMPORTANCE_DEFAULT));
        subscription = repository.inbox(admin, uid, new DataCallback<List<Chat>>() {
            public void onSuccess(List<Chat> data) {
                if (!uid.equals(session.getUid())) return;
                rooms = data;
                refresh();
            }
            public void onError(String message) {
                rooms = Collections.emptyList();
                refresh();
            }
        });
    }

    private static SharedPreferences prefs(Context c, String uid) {
        return c.getSharedPreferences("chat_" + uid, Context.MODE_PRIVATE);
    }

    static boolean unread(Context c, String uid, boolean admin, Chat room) {
        return room.unread(admin, prefs(c, uid).getString(room.id, null));
    }

    static void viewing(String id) { visible = id; }

    static void leave(String id) {
        if (id.equals(visible)) visible = null;
    }

    static void seen(Context c, String uid, String id, String last) {
        prefs(c, uid).edit().putString(id, last).apply();
        c.getSystemService(NotificationManager.class).cancel(uid + ":" + id, 1);
    }

    public void refresh() {
        Context c = button.getContext();
        int count = 0;
        for (Chat room : rooms) {
            if (!unread(c, uid, admin, room) || room.id.equals(visible)) continue;
            count++;
            SharedPreferences state = prefs(c, uid);
            String key = "notified:" + room.id;
            if (room.lastId.equals(state.getString(key, null))) continue;
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) continue;
            Intent intent = new Intent(c, ChatActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("room", room.id).putExtra("account", uid);
            PendingIntent tap = PendingIntent.getActivity(c, (uid + room.id).hashCode(), intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification notification = new Notification.Builder(c, CHANNEL)
                    .setSmallIcon(R.drawable.ic_chat_message).setContentTitle(c.getString(R.string.chat_title))
                    .setContentText(c.getString(R.string.chat_new)).setContentIntent(tap)
                    .setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();
            c.getSystemService(NotificationManager.class).notify(uid + ":" + room.id, 1, notification);
            state.edit().putString(key, room.lastId).apply();
        }
        button.setText(count == 0 ? c.getString(R.string.chat_title) : c.getString(R.string.chat_badge, count));
    }

    public void stop(boolean logout) {
        subscription.remove();
        if (logout) {
            NotificationManager manager = button.getContext().getSystemService(NotificationManager.class);
            for (Chat room : rooms) manager.cancel(uid + ":" + room.id, 1);
        }
    }
}
