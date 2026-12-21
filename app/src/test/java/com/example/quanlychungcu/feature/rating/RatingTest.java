package com.example.quanlychungcu.feature.rating;

import com.example.quanlychungcu.feature.rating.model.Rating;
import java.time.Instant;
import java.time.YearMonth;
import org.junit.Test;
import static org.junit.Assert.*;

public class RatingTest {
    @Test public void boundariesUseVietnamTime() {
        assertEquals(Instant.parse("2026-12-31T17:00:00Z"), Rating.start(YearMonth.of(2027, 1)).toInstant());
    }

    @Test public void statsCountEachReviewOnce() {
        Rating.Stats stats = new Rating.Stats();
        assertEquals(0, stats.average(), 0.01);
        stats.add(5);
        stats.add(3);
        assertEquals(2, stats.count);
        assertEquals(4, stats.average(), 0.01);
        assertEquals(1, stats.stars[5]);
    }
}
