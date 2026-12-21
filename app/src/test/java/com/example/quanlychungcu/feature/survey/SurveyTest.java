package com.example.quanlychungcu.feature.survey;

import com.example.quanlychungcu.feature.survey.model.Survey;
import org.junit.Test;
import static org.junit.Assert.*;

public class SurveyTest {
    @Test public void rejectsDuplicateAndEmptyChoices() {
        assertTrue(Survey.options("Có\n có ").isEmpty());
        assertTrue(Survey.options("Một").isEmpty());
        assertTrue(Survey.options("1\n2\n3\n4\n5\n6").isEmpty());
        assertEquals(2, Survey.options(" Có \nKhông\n").size());
    }

    @Test public void percentageHandlesEmptyAndRounding() {
        assertEquals(0, Survey.percent(0, 0));
        assertEquals(67, Survey.percent(2, 3));
    }
}
