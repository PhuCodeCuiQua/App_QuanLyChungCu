package com.example.quanlychungcu.feature.moving;

import com.example.quanlychungcu.feature.moving.model.MoveRequest;
import org.junit.Test;
import static org.junit.Assert.*;

public class MoveRequestTest {
    @Test public void normalizesVietnamesePhone() {
        assertEquals("0901234567", MoveRequest.phone("+84 901-234-567"));
        assertTrue(MoveRequest.validPhone("02812345678"));
        assertFalse(MoveRequest.validPhone("01234"));
        assertFalse(MoveRequest.validPhone("0000000000"));
    }

    @Test public void olderRequestsHaveUnknownDirection() {
        assertNull(new MoveRequest().direction);
    }
}
