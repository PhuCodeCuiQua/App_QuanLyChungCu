package com.example.quanlychungcu.feature.home.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public class AccountViewModelTest {
    @Test public void requiresCurrentAndDistinctConfirmedPassword() {
        assertNotEquals(0, AccountViewModel.validate("", "abcdef", "abcdef"));
        assertNotEquals(0, AccountViewModel.validate("old123", "abc", "abc"));
        assertNotEquals(0, AccountViewModel.validate("old123", "abcdef", "abcdeg"));
        assertNotEquals(0, AccountViewModel.validate("old123", "old123", "old123"));
        assertEquals(0, AccountViewModel.validate("old123", "abcdef", "abcdef"));
    }
}
