package com.example.quanlychungcu.feature.chat.model;

import com.google.firebase.firestore.DocumentId;
import java.util.Date;

public final class Chat {
    @DocumentId public String id;
    public String name, apartment, lastId;
    public boolean fromAdmin;
    public Date updatedAt;

    public boolean unread(boolean admin, String seen) {
        return admin != fromAdmin && lastId != null && !lastId.equals(seen);
    }

    public static final class Message {
        @DocumentId public String id;
        public String sender, text;
        public Date sentAt;
        public boolean photo;
    }
}
