package com.gdb.services;

import java.time.LocalDateTime;

import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.BlacklistedAadharOrCompanyException;
import com.gdb.exceptions.InvalidAadharException;
import com.gdb.exceptions.InvalidAgeException;
import com.gdb.models.CurrentAccount;
import com.gdb.models.Privilege;
import com.gdb.repositories.IAccountRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * AccountServiceCurrentImpl
 * Strategy implementation responsible for opening a new Current Account.
 * Validates that no duplicate account exists for the company and that the
 * company is not blacklisted before registering the account in the system.
 */
public class AccountServiceCurrentImpl implements IAccountServiceImpl {

    private static final Logger logger = LogManager.getLogger(AccountServiceCurrentImpl.class);

    private IAccountRepository accountRepository;

    public AccountServiceCurrentImpl(IAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public OpenAccountResponse open(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException {

        OpenCurrentAccountDTO request = (OpenCurrentAccountDTO) openAccountDTO;

        logger.info("New current account request received — Company: {} (Reg#: {})",
                request.getCompanyName(), request.getRegistrationNumber());

        // Rule 1: No active current account should already be linked to this registration number
        logger.trace("Step 1: Checking for an existing current account — Reg#: {}",
                request.getRegistrationNumber());
        rejectDuplicateCurrentAccount(request.getRegistrationNumber());
        logger.trace("Step 1 PASSED: No duplicate current account found");

        // Rule 2: Company must not be on the blacklist
        logger.trace("Step 2: Screening company against the blacklist — Reg#: {}",
                request.getRegistrationNumber());
        validateCompanyNotBlacklisted(request.getRegistrationNumber());
        logger.trace("Step 2 PASSED: Company is not blacklisted");

        // Allocate a new unique account number
        String generatedAccNum = assignNewAccountNumber();
        request.setAccountNumber(generatedAccNum);
        logger.trace("Step 3: Account number assigned — {}", generatedAccNum);

        // Construct the CurrentAccount entity and activate it
        CurrentAccount newAccount = buildCurrentAccount(request, generatedAccNum);
        newAccount.setActive(true);
        newAccount.setActivatedDate(LocalDateTime.now());
        logger.trace("Step 4: CurrentAccount entity created and set to ACTIVE");

        // Save the account to the data store
        persistAccount(newAccount);
        logger.trace("Step 5: Account persisted to repository");

        // Confirm account creation to the console
        printSuccessMessage(newAccount.getAccountNumber());

        logger.info("Current account {} registered successfully — Company: {}",
                generatedAccNum, request.getCompanyName());

        return new OpenAccountResponse(request);
    }

    //
    // PRIVATE HELPERS
    //

    /** Throws AccountAlreadyExistsException if an active current account exists for this registration number. */
    private boolean rejectDuplicateCurrentAccount(String registrationNumber) throws AccountAlreadyExistsException {
        if (accountRepository.checkIfCurrentAccountExists(registrationNumber)) {
            logger.warn("Duplicate current account detected — Reg#: {} — request rejected", registrationNumber);
            throw new AccountAlreadyExistsException(
                    "A current account is already active under this company registration number");
        }
        return false;
    }

    /** Throws BlacklistedAadharOrCompanyException if the company is on the blacklist. */
    private boolean validateCompanyNotBlacklisted(String registrationNumber)
            throws BlacklistedAadharOrCompanyException {
        if (accountRepository.checkIfCompanyIsBlacklisted(registrationNumber)) {
            logger.warn("Blacklisted company registration attempted account opening — Reg#: {}",
                    registrationNumber);
            throw new BlacklistedAadharOrCompanyException(
                    "This company registration number is flagged and cannot be used");
        }
        return false;
    }

    /** Delegates account number generation to the repository layer. */
    private String assignNewAccountNumber() {
        return accountRepository.generateAccountNumber();
    }

    /** Constructs a CurrentAccount domain entity from the supplied request DTO. */
    private CurrentAccount buildCurrentAccount(OpenCurrentAccountDTO dto, String accountNumber) {
        return new CurrentAccount(
                accountNumber,
                dto.getName(),
                dto.getInitialAmount(),
                Privilege.valueOf(dto.getPrivilegeDTO().name()),
                dto.getPinNumber(),
                dto.getCompanyName(),
                dto.getWebsiteURL(),
                dto.getRegistrationNumber());
    }

    /** Persists the new account record to the account store via the repository. */
    private void persistAccount(CurrentAccount account) {
        accountRepository.storeAccountInformation(account);
    }

    /** Prints a console confirmation upon successful account registration. */
    private void printSuccessMessage(String accountNumber) {
        System.out.println("Current Account [" + accountNumber + "] has been registered successfully.");
    }
}
