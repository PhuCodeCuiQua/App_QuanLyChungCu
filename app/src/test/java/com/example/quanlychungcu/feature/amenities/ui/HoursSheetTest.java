package com.example.quanlychungcu.feature.amenities.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public class HoursSheetTest {
    @Test public void requiresOrderedSameDayTimes() {
        assertTrue(HoursSheet.valid("00:00", "23:59"));
        assertFalse(HoursSheet.valid("09:00", "09:00"));
        assertFalse(HoursSheet.valid("21:00", "06:00"));
        assertFalse(HoursSheet.valid("05:60", "18:00"));
        assertFalse(HoursSheet.valid("5:00", "24:00"));
    }
}
