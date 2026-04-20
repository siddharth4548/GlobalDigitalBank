package com.gdb.services;

import com.gdb.dtos.*;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.*;
import com.gdb.repositories.IAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountServiceCurrentImpl.
 * Uses Mockito to mock IAccountRepository.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceCurrentImplTest {

    @Mock
    private IAccountRepository accountRepository;

    private AccountServiceCurrentImpl currentImpl;

    // ── Helper ─────────────────────────────────────────────────

    private OpenCurrentAccountDTO buildValidDTO() {
        return new OpenCurrentAccountDTO(
                "TechCorp Pvt Ltd",
                PrivilegeDTO.GOLD,
                "5678",
                50000.0,
                "TechCorp Solutions",
                "https://www.techcorp.com",
                "U72900KA2020PTC123456"
        );
    }

    @BeforeEach
    void setUp() {
        currentImpl = new AccountServiceCurrentImpl(accountRepository);
    }

    // ─────────────────────────────────────────────
    // Positive
    // ─────────────────────────────────────────────

    @Test
    void open_allValidInputs_shouldReturnOpenAccountResponse()
            throws InvalidAgeException, BlacklistedAadharOrCompanyException,
            AccountAlreadyExistsException, InvalidAadharException {

        when(accountRepository.checkIfCurrentAccountExists("U72900KA2020PTC123456")).thenReturn(false);
        when(accountRepository.checkIfCompanyIsBlacklisted("U72900KA2020PTC123456")).thenReturn(false);
        when(accountRepository.generateAccountNumber()).thenReturn("2051");
        when(accountRepository.storeAccountInformation(any())).thenReturn(true);

        OpenCurrentAccountDTO dto = buildValidDTO();
        OpenAccountResponse response = currentImpl.open(dto);

        assertNotNull(response);
        assertEquals("2051", dto.getAccountNumber());
    }

    @Test
    void open_allValid_shouldCallStoreAccountInformation()
            throws InvalidAgeException, BlacklistedAadharOrCompanyException,
            AccountAlreadyExistsException, InvalidAadharException {

        when(accountRepository.checkIfCurrentAccountExists("U72900KA2020PTC123456")).thenReturn(false);
        when(accountRepository.checkIfCompanyIsBlacklisted("U72900KA2020PTC123456")).thenReturn(false);
        when(accountRepository.generateAccountNumber()).thenReturn("2052");
        when(accountRepository.storeAccountInformation(any())).thenReturn(true);

        currentImpl.open(buildValidDTO());

        verify(accountRepository, times(1)).storeAccountInformation(any());
    }

    // ─────────────────────────────────────────────
    // Negative
    // ─────────────────────────────────────────────

    @Test
    void open_currentAccountAlreadyExists_shouldThrowAccountAlreadyExistsException() {
        when(accountRepository.checkIfCurrentAccountExists("U72900KA2020PTC123456")).thenReturn(true);

        assertThrows(AccountAlreadyExistsException.class, () -> currentImpl.open(buildValidDTO()));

        // Store should never be called
        verify(accountRepository, never()).storeAccountInformation(any());
    }

    @Test
    void open_companyIsBlacklisted_shouldThrowBlacklistedException() {
        when(accountRepository.checkIfCurrentAccountExists("U72900KA2020PTC123456")).thenReturn(false);
        when(accountRepository.checkIfCompanyIsBlacklisted("U72900KA2020PTC123456")).thenReturn(true);

        assertThrows(BlacklistedAadharOrCompanyException.class, () -> currentImpl.open(buildValidDTO()));

        verify(accountRepository, never()).storeAccountInformation(any());
    }
}
