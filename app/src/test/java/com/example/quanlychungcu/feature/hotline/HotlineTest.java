package com.example.quanlychungcu.feature.hotline;

import com.example.quanlychungcu.feature.hotline.model.Hotline;
import org.junit.Test;
import static org.junit.Assert.*;

public class HotlineTest {
    @Test public void acceptsLocalAndServiceNumbers() {
        assertEquals("0901234567", Hotline.normalize("+84 901 234 567"));
        assertTrue(Hotline.valid(Hotline.normalize("(028) 1234-5678")));
        assertTrue(Hotline.valid("18001234"));
    }

    @Test public void rejectsDialCommandsAndEmergencyOverrides() {
        for (String number : new String[]{"", "113", "0000000000", "*123#", "0901234567,1", "tel:0901234567"})
            assertFalse(Hotline.valid(Hotline.normalize(number)));
    }
}
