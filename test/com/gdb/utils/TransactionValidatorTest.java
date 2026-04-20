package com.gdb.utils;

import com.gdb.exceptions.InvalidInputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TransactionValidator.
 * Tests: validateAccountNumber, validatePin, validateWithdrawAmount, validateTransferAmount.
 */
class TransactionValidatorTest {

    private TransactionValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TransactionValidator();
    }

    // ─────────────────────────────────────────────
    // validateAccountNumber
    // ─────────────────────────────────────────────

    @Test
    void validateAccountNumber_validFourDigits_shouldPass() {
        assertDoesNotThrow(() -> validator.validateAccountNumber("1001"));
    }

    @Test
    void validateAccountNumber_validFourDigitsMax_shouldPass() {
        assertDoesNotThrow(() -> validator.validateAccountNumber("9999"));
    }

    @Test
    void validateAccountNumber_threeDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAccountNumber("100"));
    }

    @Test
    void validateAccountNumber_fiveDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAccountNumber("10001"));
    }

    @Test
    void validateAccountNumber_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAccountNumber(null));
    }

    @Test
    void validateAccountNumber_containsLetters_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAccountNumber("ABCD"));
    }

    @Test
    void validateAccountNumber_emptyString_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAccountNumber(""));
    }

    @Test
    void validateAccountNumber_allZeros_shouldPass() {
        // Edge: 0000 is technically 4 digits
        assertDoesNotThrow(() -> validator.validateAccountNumber("0000"));
    }

    // ─────────────────────────────────────────────
    // validatePin
    // ─────────────────────────────────────────────

    @Test
    void validatePin_validPin_shouldPass() {
        assertDoesNotThrow(() -> validator.validatePin("4321"));
    }

    @Test
    void validatePin_allNines_shouldPass() {
        assertDoesNotThrow(() -> validator.validatePin("9999"));
    }

    @Test
    void validatePin_threeDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin("123"));
    }

    @Test
    void validatePin_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin(null));
    }

    @Test
    void validatePin_containsLetters_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin("12ab"));
    }

    // ─────────────────────────────────────────────
    // validateWithdrawAmount
    // ─────────────────────────────────────────────

    @Test
    void validateWithdrawAmount_validAmount_shouldPass() {
        assertDoesNotThrow(() -> validator.validateWithdrawAmount(500.0));
    }

    @Test
    void validateWithdrawAmount_largeAmount_shouldPass() {
        assertDoesNotThrow(() -> validator.validateWithdrawAmount(99999.99));
    }

    @Test
    void validateWithdrawAmount_zero_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateWithdrawAmount(0.0));
    }

    @Test
    void validateWithdrawAmount_negative_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateWithdrawAmount(-1.0));
    }

    @Test
    void validateWithdrawAmount_smallestPositive_shouldPass() {
        // Edge: 0.01 is just above zero — must be valid
        assertDoesNotThrow(() -> validator.validateWithdrawAmount(0.01));
    }

    // ─────────────────────────────────────────────
    // validateTransferAmount
    // ─────────────────────────────────────────────

    @Test
    void validateTransferAmount_validAmount_shouldPass() {
        assertDoesNotThrow(() -> validator.validateTransferAmount(1000.0));
    }

    @Test
    void validateTransferAmount_zero_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateTransferAmount(0.0));
    }

    @Test
    void validateTransferAmount_negative_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateTransferAmount(-500.0));
    }

    @Test
    void validateTransferAmount_smallestPositive_shouldPass() {
        // Edge: 0.01 just above zero
        assertDoesNotThrow(() -> validator.validateTransferAmount(0.01));
    }
}
