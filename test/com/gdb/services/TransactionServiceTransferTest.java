package com.gdb.services;

import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.TransferModeDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.exceptions.*;
import com.gdb.models.*;
import com.gdb.repositories.IAccountRepository;
import com.gdb.repositories.ITransactionRepository;
import com.gdb.store.TransactionLogStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TransactionService.transfer().
 * Uses Mockito for repositories. Uses real TransactionLogService
 * to properly test daily limit enforcement (requires real log state).
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTransferTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private ITransactionRepository transactionRepository;

    private TransactionLogService transactionLogService;
    private TransactionService transactionService;

    // ── Helpers ────────────────────────────────────────────────

    private SavingsAccount buildActiveAccount(int id, String accNum, double balance,
                                               Privilege privilege, String pin) {
        SavingsAccount sa = new SavingsAccount(
                accNum, "Test User", balance, privilege, pin,
                LocalDate.of(1990, 1, 1), Gender.MALE, "9876543210", "600000000003");
        sa.setId(id);
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now().minusDays(10));
        return sa;
    }

    private TransferDTO buildTransferDTO(String from, String to, double amount) {
        return new TransferDTO(from, to, amount, TransferModeDTO.NEFT, "1234");
    }

    @BeforeEach
    void setUp() {
        TransactionLogStore.logs.clear();
        transactionLogService = new TransactionLogService();
        transactionService = new TransactionService(
                accountRepository, transactionRepository, transactionLogService);
    }

    @AfterEach
    void tearDown() {
        TransactionLogStore.logs.clear();
    }

    // ─────────────────────────────────────────────
    // Positive
    // ─────────────────────────────────────────────

    @Test
    void transfer_validRequest_shouldReturnTransferResponse() throws Exception {
        SavingsAccount from = buildActiveAccount(1, "1001", 30000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);
        when(transactionRepository.transferAmount(1, 2, 10000.0)).thenReturn(20000.0);

        TransferDTO dto = buildTransferDTO("1001", "1002", 10000.0);
        TransferResponse response = transactionService.transfer(dto);

        assertNotNull(response);
        assertEquals(20000.0, dto.getNewBalance());
    }

    @Test
    void transfer_success_shouldCallLogTransfer() throws Exception {
        SavingsAccount from = buildActiveAccount(1, "1001", 30000.0, Privilege.GOLD, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.GOLD, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);
        when(transactionRepository.transferAmount(1, 2, 5000.0)).thenReturn(25000.0);

        transactionService.transfer(buildTransferDTO("1001", "1002", 5000.0));

        // Verify log entry was created
        double logged = transactionLogService.getDailyTransferTotal("1001", LocalDate.now());
        assertEquals(5000.0, logged);
    }

    // ─────────────────────────────────────────────
    // Negative
    // ─────────────────────────────────────────────

    @Test
    void transfer_fromAccountNotFound_shouldThrowAccountRecordNotFoundException() throws Exception {
        when(accountRepository.getAccountByAccountNumber("9999"))
                .thenThrow(new AccountRecordNotFoundException("Not found"));

        TransferDTO dto = buildTransferDTO("9999", "1002", 1000.0);

        assertThrows(AccountRecordNotFoundException.class, () -> transactionService.transfer(dto));
        verify(transactionRepository, never()).transferAmount(anyInt(), anyInt(), anyDouble());
    }

    @Test
    void transfer_fromAccountNotActive_shouldThrowAccountNotActiveException() throws Exception {
        SavingsAccount from = buildActiveAccount(1, "1001", 30000.0, Privilege.SILVER, "1234");
        from.setActive(false);

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);

        TransferDTO dto = buildTransferDTO("1001", "1002", 1000.0);

        assertThrows(AccountNotActiveException.class, () -> transactionService.transfer(dto));
    }

    @Test
    void transfer_toAccountNotActive_shouldThrowAccountNotActiveException() throws Exception {
        SavingsAccount from = buildActiveAccount(1, "1001", 30000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");
        to.setActive(false);

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);

        TransferDTO dto = buildTransferDTO("1001", "1002", 1000.0);

        assertThrows(AccountNotActiveException.class, () -> transactionService.transfer(dto));
    }

    @Test
    void transfer_wrongPin_shouldThrowIncorrectPinNumberException() throws Exception {
        SavingsAccount from = buildActiveAccount(1, "1001", 30000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);

        TransferDTO dto = new TransferDTO("1001", "1002", 1000.0, TransferModeDTO.NEFT, "0000"); // wrong

        assertThrows(IncorrectPinNumberException.class, () -> transactionService.transfer(dto));
    }

    @Test
    void transfer_insufficientFunds_shouldThrowInsufficientFundsException() throws Exception {
        SavingsAccount from = buildActiveAccount(1, "1001", 500.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);

        TransferDTO dto = buildTransferDTO("1001", "1002", 5000.0); // more than balance

        assertThrows(InsufficientFundsException.class, () -> transactionService.transfer(dto));
    }

    @Test
    void transfer_silverDailyLimitExceeded_shouldThrowDailyTransferLimitExceededException() throws Exception {
        // SILVER daily limit = 25,000. Already transferred 24,000 today. Requesting 2,000 more.
        SavingsAccount from = buildActiveAccount(1, "1001", 100000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);

        // Pre-log 24,000 already transferred today
        transactionLogService.logTransfer(
                new FundTransfer(from, to, 24000.0, TransferMode.NEFT), 76000.0, 29000.0);

        TransferDTO dto = buildTransferDTO("1001", "1002", 2000.0); // 24000+2000 = 26000 > 25000

        assertThrows(DailyTransferLimitExceededException.class, () -> transactionService.transfer(dto));
    }

    @Test
    void transfer_goldDailyLimitExceeded_shouldThrowDailyTransferLimitExceededException() throws Exception {
        // GOLD daily limit = 50,000. Already transferred 45,000. Requesting 10,000 more.
        SavingsAccount from = buildActiveAccount(1, "1001", 200000.0, Privilege.GOLD, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.GOLD, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);

        transactionLogService.logTransfer(
                new FundTransfer(from, to, 45000.0, TransferMode.NEFT), 155000.0, 50000.0);

        TransferDTO dto = buildTransferDTO("1001", "1002", 10000.0); // 45000+10000 = 55000 > 50000

        assertThrows(DailyTransferLimitExceededException.class, () -> transactionService.transfer(dto));
    }

    // ─────────────────────────────────────────────
    // Edge
    // ─────────────────────────────────────────────

    @Test
    void transfer_exactlyAtSilverDailyLimit_shouldSucceed() throws Exception {
        // Edge: today's total = 24,000, transfer 1,000 → exactly 25,000 = limit → must PASS
        SavingsAccount from = buildActiveAccount(1, "1001", 100000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);
        when(transactionRepository.transferAmount(1, 2, 1000.0)).thenReturn(99000.0);

        // Pre-log 24,000 already transferred
        transactionLogService.logTransfer(
                new FundTransfer(from, to, 24000.0, TransferMode.NEFT), 76000.0, 29000.0);

        TransferDTO dto = buildTransferDTO("1001", "1002", 1000.0); // 24000 + 1000 = 25000 exact

        assertDoesNotThrow(() -> transactionService.transfer(dto));
    }

    @Test
    void transfer_oneRupeeAboveSilverDailyLimit_shouldFail() throws Exception {
        // Edge: today's total = 24,000, transfer 1,001 → 25,001 > 25,000 limit → must FAIL
        SavingsAccount from = buildActiveAccount(1, "1001", 100000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);

        transactionLogService.logTransfer(
                new FundTransfer(from, to, 24000.0, TransferMode.NEFT), 76000.0, 29000.0);

        TransferDTO dto = buildTransferDTO("1001", "1002", 1001.0);

        assertThrows(DailyTransferLimitExceededException.class, () -> transactionService.transfer(dto));
    }

    @Test
    void transfer_balanceDropsBelowMinimum_shouldSetWarningFlag() throws Exception {
        // SILVER minimum = 10,000. from has 11,000, transfers 2,000 → 9,000 < 10,000 → warn
        SavingsAccount from = buildActiveAccount(1, "1001", 11000.0, Privilege.SILVER, "1234");
        SavingsAccount to = buildActiveAccount(2, "1002", 5000.0, Privilege.SILVER, "5678");

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(from);
        when(accountRepository.getAccountByAccountNumber("1002")).thenReturn(to);
        when(transactionRepository.transferAmount(1, 2, 2000.0)).thenReturn(9000.0);

        TransferDTO dto = buildTransferDTO("1001", "1002", 2000.0);
        transactionService.transfer(dto);

        assertTrue(dto.getMinimumBalanceWarning());
    }
}
