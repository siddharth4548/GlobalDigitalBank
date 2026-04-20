package com.gdb.services;

import com.gdb.models.*;
import com.gdb.store.TransactionLogStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TransactionLogService.
 * Verifies correct logging and daily total calculation.
 *
 * IMPORTANT: TransactionLogStore.logs is static — cleared before each test.
 */
class TransactionLogServiceTest {

    private TransactionLogService transactionLogService;

    private SavingsAccount buildAccount(String accNum) {
        SavingsAccount sa = new SavingsAccount(
                accNum, "Test User", 50000.0, Privilege.PLATINUM, "1234",
                LocalDate.of(1990, 1, 1), Gender.MALE, "9876543210", "600000000003");
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now().minusDays(30));
        return sa;
    }

    @BeforeEach
    void setUp() {
        TransactionLogStore.logs.clear();
        transactionLogService = new TransactionLogService();
    }

    @AfterEach
    void tearDown() {
        TransactionLogStore.logs.clear();
    }

    // ─────────────────────────────────────────────
    // logWithdraw
    // ─────────────────────────────────────────────

    @Test
    void logWithdraw_singleWithdraw_shouldCreateEntryInStore() {
        transactionLogService.logWithdraw("1001", 500.0, 4500.0);

        var accountLogs = TransactionLogStore.logs.get("1001");
        assertNotNull(accountLogs);
        assertFalse(accountLogs.isEmpty());
    }

    @Test
    void logWithdraw_multipleWithdraws_shouldCreateMultipleEntries() {
        transactionLogService.logWithdraw("1001", 500.0, 9500.0);
        transactionLogService.logWithdraw("1001", 1000.0, 8500.0);

        var today = TransactionLogStore.logs.get("1001").get(LocalDate.now());
        assertNotNull(today);
        var withdrawals = today.get(TransactionType.WITHDRAW);
        assertNotNull(withdrawals);
        assertEquals(2, withdrawals.size());
    }

    // ─────────────────────────────────────────────
    // logTransfer
    // ─────────────────────────────────────────────

    @Test
    void logTransfer_shouldCreateTransferOutForSender() {
        SavingsAccount from = buildAccount("1001");
        SavingsAccount to = buildAccount("1002");
        FundTransfer transfer = new FundTransfer(from, to, 3000.0, TransferMode.NEFT);

        transactionLogService.logTransfer(transfer, 47000.0, 53000.0);

        var senderLogs = TransactionLogStore.logs.get("1001");
        assertNotNull(senderLogs);
        var today = senderLogs.get(LocalDate.now());
        assertNotNull(today);
        assertNotNull(today.get(TransactionType.TRANSFER_OUT));
        assertEquals(1, today.get(TransactionType.TRANSFER_OUT).size());
    }

    @Test
    void logTransfer_shouldCreateTransferInForReceiver() {
        SavingsAccount from = buildAccount("1001");
        SavingsAccount to = buildAccount("1002");
        FundTransfer transfer = new FundTransfer(from, to, 3000.0, TransferMode.IMPS);

        transactionLogService.logTransfer(transfer, 47000.0, 53000.0);

        var receiverLogs = TransactionLogStore.logs.get("1002");
        assertNotNull(receiverLogs);
        var today = receiverLogs.get(LocalDate.now());
        assertNotNull(today);
        assertNotNull(today.get(TransactionType.TRANSFER_IN));
    }

    // ─────────────────────────────────────────────
    // getDailyTransferTotal
    // ─────────────────────────────────────────────

    @Test
    void getDailyTransferTotal_noTransfersYet_shouldReturnZero() {
        // Edge: brand new account — must return 0 safely without errors
        double total = transactionLogService.getDailyTransferTotal("1001", LocalDate.now());
        assertEquals(0.0, total);
    }

    @Test
    void getDailyTransferTotal_singleTransferLogged_shouldReturnCorrectTotal() {
        SavingsAccount from = buildAccount("1001");
        SavingsAccount to = buildAccount("1002");
        FundTransfer transfer = new FundTransfer(from, to, 5000.0, TransferMode.RTGS);
        transactionLogService.logTransfer(transfer, 45000.0, 55000.0);

        double total = transactionLogService.getDailyTransferTotal("1001", LocalDate.now());
        assertEquals(5000.0, total);
    }

    @Test
    void getDailyTransferTotal_multipleTransfersLogged_shouldSumCorrectly() {
        SavingsAccount from = buildAccount("1001");
        SavingsAccount to = buildAccount("1002");

        transactionLogService.logTransfer(new FundTransfer(from, to, 5000.0, TransferMode.NEFT), 45000.0, 55000.0);
        transactionLogService.logTransfer(new FundTransfer(from, to, 3000.0, TransferMode.IMPS), 42000.0, 58000.0);

        double total = transactionLogService.getDailyTransferTotal("1001", LocalDate.now());
        assertEquals(8000.0, total);
    }

    @Test
    void getDailyTransferTotal_differentAccount_shouldReturnZero() {
        // Positive: 1001 has transfers but 1003 is queried — should return 0
        SavingsAccount from = buildAccount("1001");
        SavingsAccount to = buildAccount("1002");
        transactionLogService.logTransfer(new FundTransfer(from, to, 5000.0, TransferMode.NEFT), 45000.0, 55000.0);

        double total = transactionLogService.getDailyTransferTotal("1003", LocalDate.now());
        assertEquals(0.0, total);
    }

    @Test
    void getDailyTransferTotal_differentDate_shouldReturnZero() {
        // Edge: logged today, queried for yesterday — should return 0
        SavingsAccount from = buildAccount("1001");
        SavingsAccount to = buildAccount("1002");
        transactionLogService.logTransfer(new FundTransfer(from, to, 5000.0, TransferMode.NEFT), 45000.0, 55000.0);

        double total = transactionLogService.getDailyTransferTotal("1001", LocalDate.now().minusDays(1));
        assertEquals(0.0, total);
    }
}
