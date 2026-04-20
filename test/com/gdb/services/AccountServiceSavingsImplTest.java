package com.gdb.services;

import com.gdb.apis.integrations.IAadharApiService;
import com.gdb.dtos.*;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.*;
import com.gdb.repositories.IAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountServiceSavingsImpl.
 * Uses Mockito to mock IAccountRepository and IAadharApiService.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceSavingsImplTest {

    @Mock
    private IAccountRepository accountRepository;

    @Mock
    private IAadharApiService aadharApiService;

    private AccountServiceSavingsImpl savingsImpl;

    // ── Helper ─────────────────────────────────────────────────

    private OpenSavingsAccountDTO buildValidDTO(LocalDate dob) {
        return new OpenSavingsAccountDTO(
                "Ravi Kumar",
                "9876543210",
                GenderDTO.MALE,
                dob,
                "600000000003",
                20000.0,
                PrivilegeDTO.GOLD,
                "1234"
        );
    }

    @BeforeEach
    void setUp() {
        savingsImpl = new AccountServiceSavingsImpl(accountRepository, aadharApiService);
    }

    // ─────────────────────────────────────────────
    // Positive
    // ─────────────────────────────────────────────

    @Test
    void open_allValidInputs_shouldReturnOpenAccountResponse()
            throws InvalidAgeException, BlacklistedAadharOrCompanyException,
            AccountAlreadyExistsException, InvalidAadharException {

        when(accountRepository.checkIfSavingsAccountExists("600000000003")).thenReturn(false);
        when(accountRepository.checkIfAadharIsBlacklisted("600000000003")).thenReturn(false);
        when(aadharApiService.checkIfAadharIsValid("600000000003")).thenReturn(true);
        when(accountRepository.generateAccountNumber()).thenReturn("1026");
        when(accountRepository.storeAccountInformation(any())).thenReturn(true);

        OpenSavingsAccountDTO dto = buildValidDTO(LocalDate.of(1995, 6, 15));
        OpenAccountResponse response = savingsImpl.open(dto);

        assertNotNull(response);
        assertEquals("1026", dto.getAccountNumber());
    }

    @Test
    void open_allValid_shouldCallStoreAccountInformation()
            throws InvalidAgeException, BlacklistedAadharOrCompanyException,
            AccountAlreadyExistsException, InvalidAadharException {

        when(accountRepository.checkIfSavingsAccountExists("600000000003")).thenReturn(false);
        when(accountRepository.checkIfAadharIsBlacklisted("600000000003")).thenReturn(false);
        when(aadharApiService.checkIfAadharIsValid("600000000003")).thenReturn(true);
        when(accountRepository.generateAccountNumber()).thenReturn("1027");
        when(accountRepository.storeAccountInformation(any())).thenReturn(true);

        savingsImpl.open(buildValidDTO(LocalDate.of(1990, 1, 1)));

        // Verify that store was called exactly once
        verify(accountRepository, times(1)).storeAccountInformation(any());
    }

    // ─────────────────────────────────────────────
    // Negative
    // ─────────────────────────────────────────────

    @Test
    void open_underEighteen_shouldThrowInvalidAgeException() {
        // Age = 17 years — must fail
        OpenSavingsAccountDTO dto = buildValidDTO(LocalDate.now().minusYears(17));

        assertThrows(InvalidAgeException.class, () -> savingsImpl.open(dto));

        // Repository should never be queried if age fails
        verify(accountRepository, never()).checkIfSavingsAccountExists(any());
    }

    @Test
    void open_savingsAccountAlreadyExists_shouldThrowAccountAlreadyExistsException() {
        when(accountRepository.checkIfSavingsAccountExists("600000000003")).thenReturn(true);

        OpenSavingsAccountDTO dto = buildValidDTO(LocalDate.of(1990, 1, 1));

        assertThrows(AccountAlreadyExistsException.class, () -> savingsImpl.open(dto));
        verify(aadharApiService, never()).checkIfAadharIsValid(any());
    }

    @Test
    void open_aadharBlacklisted_shouldThrowBlacklistedException() {
        when(accountRepository.checkIfSavingsAccountExists("600000000003")).thenReturn(false);
        when(accountRepository.checkIfAadharIsBlacklisted("600000000003")).thenReturn(true);

        OpenSavingsAccountDTO dto = buildValidDTO(LocalDate.of(1990, 1, 1));

        assertThrows(BlacklistedAadharOrCompanyException.class, () -> savingsImpl.open(dto));
        verify(aadharApiService, never()).checkIfAadharIsValid(any());
    }

    @Test
    void open_aadharInvalidPerApi_shouldThrowInvalidAadharException() {
        when(accountRepository.checkIfSavingsAccountExists("600000000003")).thenReturn(false);
        when(accountRepository.checkIfAadharIsBlacklisted("600000000003")).thenReturn(false);
        when(aadharApiService.checkIfAadharIsValid("600000000003")).thenReturn(false);

        OpenSavingsAccountDTO dto = buildValidDTO(LocalDate.of(1990, 1, 1));

        assertThrows(InvalidAadharException.class, () -> savingsImpl.open(dto));
        verify(accountRepository, never()).storeAccountInformation(any());
    }

    // ─────────────────────────────────────────────
    // Edge
    // ─────────────────────────────────────────────

    @Test
    void open_exactlyEighteenYearsOld_shouldPass()
            throws InvalidAgeException, BlacklistedAadharOrCompanyException,
            AccountAlreadyExistsException, InvalidAadharException {
        // Edge: exactly 18 today — boundary — must PASS
        LocalDate exactlyEighteen = LocalDate.now().minusYears(18);

        when(accountRepository.checkIfSavingsAccountExists("600000000003")).thenReturn(false);
        when(accountRepository.checkIfAadharIsBlacklisted("600000000003")).thenReturn(false);
        when(aadharApiService.checkIfAadharIsValid("600000000003")).thenReturn(true);
        when(accountRepository.generateAccountNumber()).thenReturn("1028");
        when(accountRepository.storeAccountInformation(any())).thenReturn(true);

        OpenSavingsAccountDTO dto = buildValidDTO(exactlyEighteen);
        assertDoesNotThrow(() -> savingsImpl.open(dto));
    }
}
