package com.example.quanlychungcu.feature.ticket.model;

import com.example.quanlychungcu.core.model.TicketStatus;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class TicketStatusTransitionTest {
    @Test
    public void canTransition_allNineStatusPairs_onlyAllowsNextSteps() {
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.OPEN, TicketStatus.OPEN));
        assertTrue(TicketStatusTransition.canTransition(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.OPEN, TicketStatus.RESOLVED));
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.IN_PROGRESS, TicketStatus.OPEN));
        assertFalse(TicketStatusTransition.canTransition(
                TicketStatus.IN_PROGRESS, TicketStatus.IN_PROGRESS));
        assertTrue(TicketStatusTransition.canTransition(
                TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED));
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.RESOLVED, TicketStatus.OPEN));
        assertFalse(TicketStatusTransition.canTransition(
                TicketStatus.RESOLVED, TicketStatus.IN_PROGRESS));
        assertFalse(TicketStatusTransition.canTransition(
                TicketStatus.RESOLVED, TicketStatus.RESOLVED));
    }

    @Test
    public void canTransition_nullOrUnknownStatus_returnsFalse() {
        assertFalse(TicketStatusTransition.canTransition(null, TicketStatus.OPEN));
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.OPEN, null));
        assertFalse(TicketStatusTransition.canTransition("UNKNOWN", TicketStatus.OPEN));
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.OPEN, "UNKNOWN"));
        assertFalse(TicketStatusTransition.canTransition("", TicketStatus.OPEN));
        assertFalse(TicketStatusTransition.canTransition(TicketStatus.OPEN, ""));
    }

    @Test
    public void nextStatus_knownStatusesReturnsNext_unknownOrNullReturnsNull() {
        assertTrue(TicketStatus.IN_PROGRESS.equals(
                TicketStatusTransition.nextStatus(TicketStatus.OPEN)));
        assertTrue(TicketStatus.RESOLVED.equals(
                TicketStatusTransition.nextStatus(TicketStatus.IN_PROGRESS)));
        assertNull(TicketStatusTransition.nextStatus(TicketStatus.RESOLVED));
        assertNull(TicketStatusTransition.nextStatus(null));
        assertNull(TicketStatusTransition.nextStatus("UNKNOWN"));
    }

    @Test
    public void isResolutionRequired_onlyResolvedRequiresResolution() {
        assertFalse(TicketStatusTransition.isResolutionRequired(TicketStatus.OPEN));
        assertFalse(TicketStatusTransition.isResolutionRequired(TicketStatus.IN_PROGRESS));
        assertTrue(TicketStatusTransition.isResolutionRequired(TicketStatus.RESOLVED));
        assertFalse(TicketStatusTransition.isResolutionRequired(null));
    }

    @Test
    public void isResolutionValid_resolvedRequiresNonBlankResolution() {
        assertFalse(TicketStatusTransition.isResolutionValid(TicketStatus.RESOLVED, null));
        assertFalse(TicketStatusTransition.isResolutionValid(TicketStatus.RESOLVED, ""));
        assertFalse(TicketStatusTransition.isResolutionValid(TicketStatus.RESOLVED, "   "));
        assertTrue(TicketStatusTransition.isResolutionValid(TicketStatus.RESOLVED, "đã sửa xong"));
    }

    @Test
    public void isResolutionValid_otherStatusesAllowAnyResolution() {
        assertTrue(TicketStatusTransition.isResolutionValid(TicketStatus.OPEN, null));
        assertTrue(TicketStatusTransition.isResolutionValid(TicketStatus.OPEN, "bất kỳ"));
        assertTrue(TicketStatusTransition.isResolutionValid(TicketStatus.IN_PROGRESS, null));
        assertTrue(TicketStatusTransition.isResolutionValid(TicketStatus.IN_PROGRESS, "bất kỳ"));
    }

    @Test
    public void isValidUpdate_requiresValidStepAndResolution() {
        assertTrue(TicketStatusTransition.isValidUpdate(
                TicketStatus.OPEN, TicketStatus.IN_PROGRESS, null));
        assertTrue(TicketStatusTransition.isValidUpdate(
                TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, "đã sửa xong"));
        assertFalse(TicketStatusTransition.isValidUpdate(
                TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, "   "));
        assertFalse(TicketStatusTransition.isValidUpdate(
                TicketStatus.OPEN, TicketStatus.RESOLVED, "đã sửa xong"));
        assertFalse(TicketStatusTransition.isValidUpdate(
                TicketStatus.IN_PROGRESS, TicketStatus.OPEN, null));
    }
}
