package com.example.quanlychungcu.feature.chat;

import com.example.quanlychungcu.feature.chat.model.Chat;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChatTest {
    @Test public void onlyIncomingUnseenMessagesNotify() {
        Chat room = new Chat();
        room.lastId = "new";
        assertTrue(room.unread(true, null));
        assertFalse(room.unread(false, null));
        assertFalse(room.unread(true, "new"));
        room.fromAdmin = true;
        assertTrue(room.unread(false, "old"));
        assertFalse(room.unread(true, "old"));
    }
}
