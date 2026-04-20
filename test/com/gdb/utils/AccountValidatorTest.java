package com.gdb.utils;

import com.gdb.dtos.PrivilegeDTO;
import com.gdb.exceptions.InvalidInputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AccountValidator.
 * Tests all validation methods: Positive, Negative, Edge cases.
 */
class AccountValidatorTest {

    private AccountValidator validator;

    @BeforeEach
    void setUp() {
        validator = new AccountValidator();
    }

    // ─────────────────────────────────────────────
    // validateName
    // ─────────────────────────────────────────────

    @Test
    void validateName_validFullName_shouldPass() {
        assertDoesNotThrow(() -> validator.validateName("John Doe"));
    }

    @Test
    void validateName_validSingleWordName_shouldPass() {
        assertDoesNotThrow(() -> validator.validateName("Siddharth"));
    }

    @Test
    void validateName_nameWithDot_shouldPass() {
        assertDoesNotThrow(() -> validator.validateName("A.P.J. Abdul Kalam"));
    }

    @Test
    void validateName_tooShortTwoChars_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateName("Jo"));
    }

    @Test
    void validateName_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateName(null));
    }

    @Test
    void validateName_containsDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateName("John123"));
    }

    @Test
    void validateName_onlySpaces_shouldPass() {
        // NOTE: The current regex [a-zA-Z .]+ allows whitespace-only strings of length >= 3.
        // "   " has 3 chars and only spaces which match the regex — it passes.
        // This test documents the ACTUAL validator behaviour.
        // If you want to reject whitespace-only names in the future,
        // add name.trim().isEmpty() check to AccountValidator.validateName().
        assertDoesNotThrow(() -> validator.validateName("   "));
    }

    @Test
    void validateName_emptyString_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateName(""));
    }

    @Test
    void validateName_exactlyThreeChars_shouldPass() {
        // Edge: boundary check at exactly 3 characters
        assertDoesNotThrow(() -> validator.validateName("Raj"));
    }

    // ─────────────────────────────────────────────
    // validatePhoneNumber
    // ─────────────────────────────────────────────

    @Test
    void validatePhoneNumber_validTenDigits_shouldPass() {
        assertDoesNotThrow(() -> validator.validatePhoneNumber("9876543210"));
    }

    @Test
    void validatePhoneNumber_nineDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePhoneNumber("987654321"));
    }

    @Test
    void validatePhoneNumber_elevenDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePhoneNumber("98765432100"));
    }

    @Test
    void validatePhoneNumber_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePhoneNumber(null));
    }

    @Test
    void validatePhoneNumber_containsLetters_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePhoneNumber("9876abc210"));
    }

    @Test
    void validatePhoneNumber_allZeros_shouldPass() {
        // Edge: 10 zeros is technically 10 digits
        assertDoesNotThrow(() -> validator.validatePhoneNumber("0000000000"));
    }

    // ─────────────────────────────────────────────
    // validateAadharNumber
    // ─────────────────────────────────────────────

    @Test
    void validateAadharNumber_validTwelveDigits_shouldPass() {
        assertDoesNotThrow(() -> validator.validateAadharNumber("123456789012"));
    }

    @Test
    void validateAadharNumber_elevenDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAadharNumber("12345678901"));
    }

    @Test
    void validateAadharNumber_thirteenDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAadharNumber("1234567890123"));
    }

    @Test
    void validateAadharNumber_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAadharNumber(null));
    }

    @Test
    void validateAadharNumber_containsLetters_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateAadharNumber("12345ABC9012"));
    }

    // ─────────────────────────────────────────────
    // validatePin
    // ─────────────────────────────────────────────

    @Test
    void validatePin_validFourDigitPin_shouldPass() {
        assertDoesNotThrow(() -> validator.validatePin("1234"));
    }

    @Test
    void validatePin_allZeros_shouldPass() {
        // Edge: 0000 is valid
        assertDoesNotThrow(() -> validator.validatePin("0000"));
    }

    @Test
    void validatePin_threeDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin("123"));
    }

    @Test
    void validatePin_fiveDigits_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin("12345"));
    }

    @Test
    void validatePin_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin(null));
    }

    @Test
    void validatePin_containsLetters_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validatePin("abcd"));
    }

    // ─────────────────────────────────────────────
    // validateInitialAmount
    // ─────────────────────────────────────────────

    @Test
    void validateInitialAmount_positiveAmount_shouldPass() {
        assertDoesNotThrow(() -> validator.validateInitialAmount(5000.0));
    }

    @Test
    void validateInitialAmount_zero_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateInitialAmount(0.0));
    }

    @Test
    void validateInitialAmount_negativeAmount_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateInitialAmount(-100.0));
    }

    @Test
    void validateInitialAmount_smallestPositive_shouldPass() {
        // Edge: 0.01 is above zero
        assertDoesNotThrow(() -> validator.validateInitialAmount(0.01));
    }

    // ─────────────────────────────────────────────
    // validateMinimumBalance
    // ─────────────────────────────────────────────

    @Test
    void validateMinimumBalance_silverExactMinimum_shouldPass() {
        // Edge: exactly at minimum boundary — should pass
        assertDoesNotThrow(() -> validator.validateMinimumBalance(PrivilegeDTO.SILVER, 10000));
    }

    @Test
    void validateMinimumBalance_silverOneBelowMinimum_shouldThrow() {
        // Edge: one rupee below minimum — should fail
        assertThrows(InvalidInputException.class,
                () -> validator.validateMinimumBalance(PrivilegeDTO.SILVER, 9999));
    }

    @Test
    void validateMinimumBalance_goldExactMinimum_shouldPass() {
        assertDoesNotThrow(() -> validator.validateMinimumBalance(PrivilegeDTO.GOLD, 15000));
    }

    @Test
    void validateMinimumBalance_platinumExactMinimum_shouldPass() {
        assertDoesNotThrow(() -> validator.validateMinimumBalance(PrivilegeDTO.PLATINUM, 20000));
    }

    @Test
    void validateMinimumBalance_platinumAboveMinimum_shouldPass() {
        assertDoesNotThrow(() -> validator.validateMinimumBalance(PrivilegeDTO.PLATINUM, 50000));
    }

    @Test
    void validateMinimumBalance_nullPrivilege_shouldThrow() {
        assertThrows(InvalidInputException.class,
                () -> validator.validateMinimumBalance(null, 5000));
    }

    // ─────────────────────────────────────────────
    // validateCompanyName
    // ─────────────────────────────────────────────

    @Test
    void validateCompanyName_validName_shouldPass() {
        assertDoesNotThrow(() -> validator.validateCompanyName("TechCorp Solutions"));
    }

    @Test
    void validateCompanyName_twoChars_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateCompanyName("TC"));
    }

    @Test
    void validateCompanyName_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateCompanyName(null));
    }

    // ─────────────────────────────────────────────
    // validateWebsiteURL
    // ─────────────────────────────────────────────

    @Test
    void validateWebsiteURL_validHttps_shouldPass() {
        assertDoesNotThrow(() -> validator.validateWebsiteURL("https://www.techcorp.com"));
    }

    @Test
    void validateWebsiteURL_validHttp_shouldPass() {
        assertDoesNotThrow(() -> validator.validateWebsiteURL("http://techcorp.com"));
    }

    @Test
    void validateWebsiteURL_noScheme_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateWebsiteURL("www.techcorp.com"));
    }

    @Test
    void validateWebsiteURL_null_shouldThrow() {
        assertThrows(InvalidInputException.class, () -> validator.validateWebsiteURL(null));
    }

    // ─────────────────────────────────────────────
    // validateCompanyRegistrationNumber
    // ─────────────────────────────────────────────

    @Test
    void validateCompanyRegistrationNumber_validTwentyChars_shouldPass() {
        assertDoesNotThrow(() -> validator.validateCompanyRegistrationNumber("L01111TN2022PLC44433"));
    }

    @Test
    void validateCompanyRegistrationNumber_validTenChars_shouldPass() {
        // Edge: exactly at lower boundary
        assertDoesNotThrow(() -> validator.validateCompanyRegistrationNumber("ABCD123456"));
    }

    @Test
    void validateCompanyRegistrationNumber_tooShort_shouldThrow() {
        assertThrows(InvalidInputException.class,
                () -> validator.validateCompanyRegistrationNumber("ABC123"));
    }

    @Test
    void validateCompanyRegistrationNumber_null_shouldThrow() {
        assertThrows(InvalidInputException.class,
                () -> validator.validateCompanyRegistrationNumber(null));
    }
}
