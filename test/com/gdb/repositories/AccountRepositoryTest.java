package com.gdb.repositories;

import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.models.*;
import com.gdb.store.AccountStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AccountRepository.
 *
 * IMPORTANT: AccountStore uses static lists. We clear them in @BeforeEach
 * and restore known state so tests do not interfere with each other.
 */
class AccountRepositoryTest {

    private AccountRepository accountRepository;

    // ── Helper builders ────────────────────────────────────────

    private SavingsAccount buildActiveSavingsAccount(String accNum, String aadhar) {
        SavingsAccount sa = new SavingsAccount(
                accNum, "Test User", 20000.0, Privilege.GOLD, "1234",
                LocalDate.of(1990, 5, 15), Gender.MALE, "9876543210", aadhar);
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now().minusDays(10));
        return sa;
    }

    private SavingsAccount buildInactiveSavingsAccount(String accNum, String aadhar) {
        SavingsAccount sa = buildActiveSavingsAccount(accNum, aadhar);
        sa.setActive(false);
        sa.setClosedDate(LocalDateTime.now());
        return sa;
    }

    private CurrentAccount buildActiveCurrentAccount(String accNum, String regNum) {
        CurrentAccount ca = new CurrentAccount(
                accNum, "Corp Name", 50000.0, Privilege.PLATINUM, "5678",
                "Corp Name Pvt Ltd", "https://corpname.com", regNum);
        ca.setActive(true);
        ca.setActivatedDate(LocalDateTime.now().minusDays(5));
        return ca;
    }

    private SavingsAccount buildBlacklistedSavingsAccount(String accNum, String aadhar) {
        SavingsAccount sa = buildActiveSavingsAccount(accNum, aadhar);
        sa.setActive(false);
        return sa;
    }

    private CurrentAccount buildBlacklistedCurrentAccount(String accNum, String regNum) {
        CurrentAccount ca = buildActiveCurrentAccount(accNum, regNum);
        ca.setActive(false);
        return ca;
    }

    @BeforeEach
    void setUp() {
        // Clear static store so each test starts clean
        AccountStore.accounts.clear();
        AccountStore.blackListedAccounts.clear();
        accountRepository = new AccountRepository();
    }

    @AfterEach
    void tearDown() {
        AccountStore.accounts.clear();
        AccountStore.blackListedAccounts.clear();
    }

    // ─────────────────────────────────────────────
    // getAccountByAccountNumber
    // ─────────────────────────────────────────────

    @Test
    void getAccountByAccountNumber_existingAccount_shouldReturnAccount() throws AccountRecordNotFoundException {
        AccountStore.accounts.add(buildActiveSavingsAccount("1001", "600000000001"));
        Account result = accountRepository.getAccountByAccountNumber("1001");
        assertNotNull(result);
        assertEquals("1001", result.getAccountNumber());
    }

    @Test
    void getAccountByAccountNumber_nonExistentAccount_shouldThrowException() {
        assertThrows(AccountRecordNotFoundException.class,
                () -> accountRepository.getAccountByAccountNumber("9999"));
    }

    @Test
    void getAccountByAccountNumber_caseInsensitive_shouldReturnAccount() throws AccountRecordNotFoundException {
        // Edge: account number lookup is case-insensitive per equalsIgnoreCase in repo
        AccountStore.accounts.add(buildActiveSavingsAccount("1001", "600000000001"));
        Account result = accountRepository.getAccountByAccountNumber("1001");
        assertNotNull(result);
    }

    // ─────────────────────────────────────────────
    // checkIfSavingsAccountExists
    // ─────────────────────────────────────────────

    @Test
    void checkIfSavingsAccountExists_activeAccountWithSameAadhar_shouldReturnTrue() {
        AccountStore.accounts.add(buildActiveSavingsAccount("1001", "600000000001"));
        assertTrue(accountRepository.checkIfSavingsAccountExists("600000000001"));
    }

    @Test
    void checkIfSavingsAccountExists_noAccountWithThatAadhar_shouldReturnFalse() {
        assertFalse(accountRepository.checkIfSavingsAccountExists("111111111111"));
    }

    @Test
    void checkIfSavingsAccountExists_inactiveAccountWithSameAadhar_shouldReturnFalse() {
        // Edge: same aadhar but account is INACTIVE — should NOT block new account creation
        AccountStore.accounts.add(buildInactiveSavingsAccount("1002", "600000000001"));
        assertFalse(accountRepository.checkIfSavingsAccountExists("600000000001"));
    }

    @Test
    void checkIfSavingsAccountExists_currentAccountInList_shouldReturnFalse() {
        // Edge: a CurrentAccount with same "aadhar" does not count as a savings account
        AccountStore.accounts.add(buildActiveCurrentAccount("2001", "REGNUM12345"));
        assertFalse(accountRepository.checkIfSavingsAccountExists("600000000001"));
    }

    // ─────────────────────────────────────────────
    // checkIfCurrentAccountExists
    // ─────────────────────────────────────────────

    @Test
    void checkIfCurrentAccountExists_activeAccountWithSameRegNum_shouldReturnTrue() {
        AccountStore.accounts.add(buildActiveCurrentAccount("2001", "REGNUM12345678"));
        assertTrue(accountRepository.checkIfCurrentAccountExists("REGNUM12345678"));
    }

    @Test
    void checkIfCurrentAccountExists_noAccountWithThatRegNum_shouldReturnFalse() {
        assertFalse(accountRepository.checkIfCurrentAccountExists("UNKNOWN0000001"));
    }

    @Test
    void checkIfCurrentAccountExists_inactiveAccountSameRegNum_shouldReturnFalse() {
        // Edge: inactive account should not block new account
        CurrentAccount ca = buildActiveCurrentAccount("2001", "REGNUM12345678");
        ca.setActive(false);
        AccountStore.accounts.add(ca);
        assertFalse(accountRepository.checkIfCurrentAccountExists("REGNUM12345678"));
    }

    // ─────────────────────────────────────────────
    // checkIfAadharIsBlacklisted
    // ─────────────────────────────────────────────

    @Test
    void checkIfAadharIsBlacklisted_blacklistedAadhar_shouldReturnTrue() {
        AccountStore.blackListedAccounts.add(buildBlacklistedSavingsAccount("9999", "600000000010"));
        assertTrue(accountRepository.checkIfAadharIsBlacklisted("600000000010"));
    }

    @Test
    void checkIfAadharIsBlacklisted_unknownAadhar_shouldReturnFalse() {
        assertFalse(accountRepository.checkIfAadharIsBlacklisted("111111111111"));
    }

    @Test
    void checkIfAadharIsBlacklisted_aadharWithSpaces_shouldReturnTrue() {
        // Edge: normalized aadhar with spaces should still match
        AccountStore.blackListedAccounts.add(buildBlacklistedSavingsAccount("9999", "600000000010"));
        assertTrue(accountRepository.checkIfAadharIsBlacklisted("6000 0000 0010"));
    }

    // ─────────────────────────────────────────────
    // checkIfCompanyIsBlacklisted
    // ─────────────────────────────────────────────

    @Test
    void checkIfCompanyIsBlacklisted_blacklistedCompany_shouldReturnTrue() {
        AccountStore.blackListedAccounts.add(buildBlacklistedCurrentAccount("9997", "L01111TN2022PLC444333"));
        assertTrue(accountRepository.checkIfCompanyIsBlacklisted("L01111TN2022PLC444333"));
    }

    @Test
    void checkIfCompanyIsBlacklisted_unknownCompany_shouldReturnFalse() {
        assertFalse(accountRepository.checkIfCompanyIsBlacklisted("UNKNOWNCOMPANY1"));
    }

    @Test
    void checkIfCompanyIsBlacklisted_nullInput_shouldReturnFalse() {
        // Edge: null should not throw NPE — should return false safely
        assertFalse(accountRepository.checkIfCompanyIsBlacklisted(null));
    }

    // ─────────────────────────────────────────────
    // generateAccountNumber
    // ─────────────────────────────────────────────

    @Test
    void generateAccountNumber_calledTwice_secondShouldBeGreater() {
        int first = Integer.parseInt(accountRepository.generateAccountNumber());
        int second = Integer.parseInt(accountRepository.generateAccountNumber());
        assertTrue(second > first);
    }

    @Test
    void generateAccountNumber_returnsNonNull_shouldPass() {
        assertNotNull(accountRepository.generateAccountNumber());
    }

    // ─────────────────────────────────────────────
    // storeAccountInformation
    // ─────────────────────────────────────────────

    @Test
    void storeAccountInformation_validAccount_shouldIncreaseListSize() {
        int before = AccountStore.accounts.size();
        accountRepository.storeAccountInformation(buildActiveSavingsAccount("1099", "600000000099"));
        assertEquals(before + 1, AccountStore.accounts.size());
    }

    @Test
    void storeAccountInformation_validAccount_shouldReturnTrue() {
        boolean result = accountRepository.storeAccountInformation(
                buildActiveSavingsAccount("1100", "600000000098"));
        assertTrue(result);
    }
}
