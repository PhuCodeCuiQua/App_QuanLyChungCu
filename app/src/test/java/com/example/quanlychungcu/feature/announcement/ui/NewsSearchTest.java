package com.example.quanlychungcu.feature.announcement.ui;

import com.example.quanlychungcu.core.model.Announcement;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class NewsSearchTest {
    @Test public void matchesVietnameseWithoutAccents() {
        assertEquals("dieu chinh dien", NewsSearch.normalize("  ĐIỀU chỉnh điện  "));
    }

    @Test public void legacyNewsHasNoLabels() {
        Announcement item = new Announcement();
        item.setTitle("Bảo trì");
        assertEquals("Bảo trì", NewsSearch.heading(item));
        item.pinned = item.hasPdf = true;
        assertEquals("Đã ghim · PDF · Bảo trì", NewsSearch.heading(item));
    }
}
