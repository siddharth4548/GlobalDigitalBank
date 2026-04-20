package com.gdb.apis;

import com.gdb.apis.integrations.StubAadharApiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for StubAadharApiService.
 * Tests whether the stub correctly validates known and unknown Aadhar numbers.
 */
class StubAadharApiServiceTest {

    private StubAadharApiService stubService;

    @BeforeEach
    void setUp() {
        stubService = new StubAadharApiService();
    }

    // ─────────────────────────────────────────────
    // Positive — known valid numbers
    // ─────────────────────────────────────────────

    @Test
    void checkIfAadharIsValid_knownValidNumber_shouldReturnTrue() {
        assertTrue(stubService.checkIfAadharIsValid("600000000003"));
    }

    @Test
    void checkIfAadharIsValid_anotherKnownValidNumber_shouldReturnTrue() {
        assertTrue(stubService.checkIfAadharIsValid("810000000000"));
    }

    @Test
    void checkIfAadharIsValid_lastKnownValidNumber_shouldReturnTrue() {
        assertTrue(stubService.checkIfAadharIsValid("810000000063"));
    }

    // ─────────────────────────────────────────────
    // Negative — unknown numbers
    // ─────────────────────────────────────────────

    @Test
    void checkIfAadharIsValid_unknownNumber_shouldReturnFalse() {
        assertFalse(stubService.checkIfAadharIsValid("999999999999"));
    }

    @Test
    void checkIfAadharIsValid_allZeros_shouldReturnFalse() {
        assertFalse(stubService.checkIfAadharIsValid("000000000000"));
    }

    @Test
    void checkIfAadharIsValid_null_shouldReturnFalse() {
        // Must not throw NullPointerException — just return false safely
        assertFalse(stubService.checkIfAadharIsValid(null));
    }

    // ─────────────────────────────────────────────
    // Edge — spaces that get normalized
    // ─────────────────────────────────────────────

    @Test
    void checkIfAadharIsValid_numberWithSpacesInBetween_shouldReturnTrue() {
        // "600 000 000 003" normalized = "600000000003" which is valid
        assertTrue(stubService.checkIfAadharIsValid("600 000 000 003"));
    }

    @Test
    void checkIfAadharIsValid_numberWithTrailingSpace_shouldReturnTrue() {
        // Trailing space gets stripped by AadharUtils.normalizeAadhar
        assertTrue(stubService.checkIfAadharIsValid("600000000003 "));
    }
}
