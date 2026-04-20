package com.gdb.services;

import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.exceptions.*;
import com.gdb.models.*;
import com.gdb.repositories.IAccountRepository;
import com.gdb.repositories.ITransactionRepository;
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
 * Unit tests for TransactionService.withdraw().
 * Uses Mockito to mock repositories and TransactionLogService.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceWithdrawTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private ITransactionRepository transactionRepository;

    @Mock
    private TransactionLogService transactionLogService;

    private TransactionService transactionService;

    // ── Helpers ────────────────────────────────────────────────

    private SavingsAccount buildActiveAccount(String accNum, double balance, Privilege privilege, String pin) {
        SavingsAccount sa = new SavingsAccount(
                accNum, "Test User", balance, privilege, pin,
                LocalDate.of(1990, 1, 1), Gender.MALE, "9876543210", "600000000003");
        sa.setId(1);
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now().minusDays(10));
        return sa;
    }

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(
                accountRepository, transactionRepository, transactionLogService);
    }

    // ─────────────────────────────────────────────
    // Positive
    // ─────────────────────────────────────────────

    @Test
    void withdraw_validRequest_shouldReturnWithdrawResponse() throws Exception {
        SavingsAccount account = buildActiveAccount("1001", 5000.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);
        when(transactionRepository.withdrawAmount(1, 1000.0)).thenReturn(4000.0);

        WithdrawDTO dto = new WithdrawDTO("1001", 1000.0, "1234");
        WithdrawResponse response = transactionService.withdraw(dto);

        assertNotNull(response);
        assertEquals(4000.0, dto.getNewBalance());
    }

    @Test
    void withdraw_success_shouldCallLogWithdraw() throws Exception {
        SavingsAccount account = buildActiveAccount("1001", 5000.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);
        when(transactionRepository.withdrawAmount(1, 500.0)).thenReturn(4500.0);

        WithdrawDTO dto = new WithdrawDTO("1001", 500.0, "1234");
        transactionService.withdraw(dto);

        // Verify that log was created after a successful withdrawal
        verify(transactionLogService, times(1)).logWithdraw(eq("1001"), eq(500.0), eq(4500.0));
    }

    // ─────────────────────────────────────────────
    // Negative
    // ─────────────────────────────────────────────

    @Test
    void withdraw_accountNotFound_shouldThrowAccountRecordNotFoundException() throws Exception {
        when(accountRepository.getAccountByAccountNumber("9999"))
                .thenThrow(new AccountRecordNotFoundException("Account not found"));

        WithdrawDTO dto = new WithdrawDTO("9999", 500.0, "1234");

        assertThrows(AccountRecordNotFoundException.class, () -> transactionService.withdraw(dto));
        verify(transactionRepository, never()).withdrawAmount(anyInt(), anyDouble());
    }

    @Test
    void withdraw_accountNotActive_shouldThrowAccountNotActiveException() throws Exception {
        SavingsAccount account = buildActiveAccount("1001", 5000.0, Privilege.SILVER, "1234");
        account.setActive(false); // deactivate

        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);

        WithdrawDTO dto = new WithdrawDTO("1001", 500.0, "1234");

        assertThrows(AccountNotActiveException.class, () -> transactionService.withdraw(dto));
        verify(transactionRepository, never()).withdrawAmount(anyInt(), anyDouble());
    }

    @Test
    void withdraw_wrongPin_shouldThrowIncorrectPinNumberException() throws Exception {
        SavingsAccount account = buildActiveAccount("1001", 5000.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);

        WithdrawDTO dto = new WithdrawDTO("1001", 500.0, "9999"); // wrong PIN

        assertThrows(IncorrectPinNumberException.class, () -> transactionService.withdraw(dto));
        verify(transactionRepository, never()).withdrawAmount(anyInt(), anyDouble());
    }

    @Test
    void withdraw_insufficientFunds_shouldThrowInsufficientFundsException() throws Exception {
        SavingsAccount account = buildActiveAccount("1001", 200.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);

        WithdrawDTO dto = new WithdrawDTO("1001", 5000.0, "1234"); // more than balance

        assertThrows(InsufficientFundsException.class, () -> transactionService.withdraw(dto));
        verify(transactionRepository, never()).withdrawAmount(anyInt(), anyDouble());
    }

    // ─────────────────────────────────────────────
    // Edge
    // ─────────────────────────────────────────────

    @Test
    void withdraw_balanceDropsBelowSilverMinimum_shouldSetWarningFlagTrue() throws Exception {
        // SILVER minimum = 10,000. Balance = 10,500, withdraw 1000 → 9500 < 10000 → warn
        SavingsAccount account = buildActiveAccount("1001", 10500.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);
        when(transactionRepository.withdrawAmount(1, 1000.0)).thenReturn(9500.0);

        WithdrawDTO dto = new WithdrawDTO("1001", 1000.0, "1234");
        transactionService.withdraw(dto);

        assertTrue(dto.getMinimumBalanceWarning());
    }

    @Test
    void withdraw_balanceStaysAboveMinimum_shouldNotSetWarningFlag() throws Exception {
        // SILVER minimum = 10,000. Balance = 20,000, withdraw 1000 → 19,000 > 10,000 → no warn
        SavingsAccount account = buildActiveAccount("1001", 20000.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);
        when(transactionRepository.withdrawAmount(1, 1000.0)).thenReturn(19000.0);

        WithdrawDTO dto = new WithdrawDTO("1001", 1000.0, "1234");
        transactionService.withdraw(dto);

        assertFalse(dto.getMinimumBalanceWarning());
    }

    @Test
    void withdraw_exactZeroBalanceAfter_shouldSucceed() throws Exception {
        // Edge: withdraw exact balance — hits 0 — still valid (InsufficientFunds checks >= 0)
        SavingsAccount account = buildActiveAccount("1001", 1000.0, Privilege.SILVER, "1234");
        when(accountRepository.getAccountByAccountNumber("1001")).thenReturn(account);
        when(transactionRepository.withdrawAmount(1, 1000.0)).thenReturn(0.0);

        WithdrawDTO dto = new WithdrawDTO("1001", 1000.0, "1234");

        assertDoesNotThrow(() -> transactionService.withdraw(dto));
    }
}
