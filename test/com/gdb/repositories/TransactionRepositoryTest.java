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
 * Unit tests for TransactionRepository.
 * Tests withdrawAmount and transferAmount against in-memory AccountStore.
 */
class TransactionRepositoryTest {

    private TransactionRepository transactionRepository;

    // ── Helpers ────────────────────────────────────────────────

    private SavingsAccount buildAccount(int id, String accNum, double balance) {
        SavingsAccount sa = new SavingsAccount(
                accNum, "Test User", balance, Privilege.GOLD, "1234",
                LocalDate.of(1990, 1, 1), Gender.MALE, "9876543210", "600000000001");
        sa.setId(id);
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now().minusDays(5));
        return sa;
    }

    @BeforeEach
    void setUp() {
        AccountStore.accounts.clear();
        transactionRepository = new TransactionRepository();
    }

    @AfterEach
    void tearDown() {
        AccountStore.accounts.clear();
    }

    // ─────────────────────────────────────────────
    // withdrawAmount
    // ─────────────────────────────────────────────

    @Test
    void withdrawAmount_validWithdrawal_shouldReturnNewBalance() throws AccountRecordNotFoundException {
        SavingsAccount acc = buildAccount(1, "1001", 5000.0);
        AccountStore.accounts.add(acc);

        double newBalance = transactionRepository.withdrawAmount(1, 1000.0);

        assertEquals(4000.0, newBalance);
        assertEquals(4000.0, acc.getBalance());
    }

    @Test
    void withdrawAmount_accountNotFound_shouldThrowException() {
        // No accounts in store — id 99 does not exist
        assertThrows(AccountRecordNotFoundException.class,
                () -> transactionRepository.withdrawAmount(99, 500.0));
    }

    @Test
    void withdrawAmount_withdrawExactBalance_shouldReturnZero() throws AccountRecordNotFoundException {
        // Edge: balance hits exactly 0 — should succeed
        SavingsAccount acc = buildAccount(2, "1002", 1000.0);
        AccountStore.accounts.add(acc);

        double newBalance = transactionRepository.withdrawAmount(2, 1000.0);

        assertEquals(0.0, newBalance);
        assertEquals(0.0, acc.getBalance());
    }

    @Test
    void withdrawAmount_partialWithdrawal_shouldUpdateBalance() throws AccountRecordNotFoundException {
        SavingsAccount acc = buildAccount(3, "1003", 10000.0);
        AccountStore.accounts.add(acc);

        transactionRepository.withdrawAmount(3, 3000.0);

        assertEquals(7000.0, acc.getBalance());
    }

    // ─────────────────────────────────────────────
    // transferAmount
    // ─────────────────────────────────────────────

    @Test
    void transferAmount_validTransfer_shouldUpdateBothBalances() throws AccountRecordNotFoundException {
        SavingsAccount from = buildAccount(10, "1010", 5000.0);
        SavingsAccount to = buildAccount(11, "1011", 1000.0);
        AccountStore.accounts.add(from);
        AccountStore.accounts.add(to);

        double fromNewBalance = transactionRepository.transferAmount(10, 11, 2000.0);

        assertEquals(3000.0, fromNewBalance);
        assertEquals(3000.0, from.getBalance());
        assertEquals(3000.0, to.getBalance());
    }

    @Test
    void transferAmount_fromAccountNotFound_shouldThrowException() {
        SavingsAccount to = buildAccount(11, "1011", 1000.0);
        AccountStore.accounts.add(to);

        assertThrows(AccountRecordNotFoundException.class,
                () -> transactionRepository.transferAmount(99, 11, 500.0));
    }

    @Test
    void transferAmount_toAccountNotFound_shouldThrowException() {
        SavingsAccount from = buildAccount(10, "1010", 5000.0);
        AccountStore.accounts.add(from);

        assertThrows(AccountRecordNotFoundException.class,
                () -> transactionRepository.transferAmount(10, 99, 500.0));
    }

    @Test
    void transferAmount_transferEntireFromBalance_shouldLeaveFromAtZero() throws AccountRecordNotFoundException {
        // Edge: transfer the full balance
        SavingsAccount from = buildAccount(20, "2001", 2000.0);
        SavingsAccount to = buildAccount(21, "2002", 500.0);
        AccountStore.accounts.add(from);
        AccountStore.accounts.add(to);

        double fromNewBalance = transactionRepository.transferAmount(20, 21, 2000.0);

        assertEquals(0.0, fromNewBalance);
        assertEquals(0.0, from.getBalance());
        assertEquals(2500.0, to.getBalance());
    }
}
