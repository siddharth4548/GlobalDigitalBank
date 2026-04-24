package com.gdb.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

import com.gdb.apis.integrations.IAadharApiService;
import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.BlacklistedAadharOrCompanyException;
import com.gdb.exceptions.InvalidAadharException;
import com.gdb.exceptions.InvalidAgeException;
import com.gdb.models.Gender;
import com.gdb.models.Privilege;
import com.gdb.models.SavingsAccount;
import com.gdb.repositories.IAccountRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * AccountServiceSavingsImpl
 * Strategy implementation responsible for opening a new Savings Account.
 * Performs age verification, duplicate detection, blacklist screening,
 * and external Aadhar API validation before registering the account.
 */
public class AccountServiceSavingsImpl implements IAccountServiceImpl {

    private static final Logger logger = LogManager.getLogger(AccountServiceSavingsImpl.class);

    private IAccountRepository accountRepository;
    private IAadharApiService aadharApiService;

    public AccountServiceSavingsImpl(IAccountRepository accountRepository, IAadharApiService aadharApiService) {
        this.accountRepository = accountRepository;
        this.aadharApiService = aadharApiService;
    }

    @Override
    public OpenAccountResponse open(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException {

        OpenSavingsAccountDTO request = (OpenSavingsAccountDTO) openAccountDTO;

        logger.info("New savings account request received — Aadhar: {}", request.getAadharNumber());

        // Rule 1: Applicant must be at least 18 years old
        logger.trace("Step 1: Verifying minimum age — DOB provided: {}", request.getDateOfBirth());
        verifyMinimumAge(request.getDateOfBirth());
        logger.trace("Step 1 PASSED: Age requirement satisfied");

        // Rule 2: No existing active savings account should be linked to this Aadhar
        logger.trace("Step 2: Checking for a pre-existing savings account — Aadhar: {}", request.getAadharNumber());
        rejectDuplicateSavingsAccount(request.getAadharNumber());
        logger.trace("Step 2 PASSED: No active duplicate account found");

        // Rule 3: Aadhar must not appear in the blacklist
        logger.trace("Step 3: Screening Aadhar against blacklist — Aadhar: {}", request.getAadharNumber());
        validateAadharNotBlacklisted(request.getAadharNumber());
        logger.trace("Step 3 PASSED: Aadhar is clear of the blacklist");

        // Rule 4: Confirm Aadhar is legitimate by consulting the external registry
        logger.info("Step 4: Contacting external Aadhar registry service — Aadhar: {}", request.getAadharNumber());
        verifyAadharViaRegistry(request.getAadharNumber());
        logger.trace("Step 4 PASSED: Aadhar confirmed valid by external registry");

        // Allocate a unique account number
        String generatedAccNum = assignNewAccountNumber();
        request.setAccountNumber(generatedAccNum);
        logger.trace("Step 5: Account number assigned — {}", generatedAccNum);

        // Construct the SavingsAccount entity and mark it active
        SavingsAccount newAccount = buildSavingsAccount(request, generatedAccNum);
        newAccount.setActive(true);
        newAccount.setActivatedDate(LocalDateTime.now());
        logger.trace("Step 6: SavingsAccount entity created and activated");

        // Persist the new account in the data store
        persistAccount(newAccount);
        logger.trace("Step 7: Account persisted to the store");

        // Display confirmation to the user
        printSuccessMessage(newAccount.getAccountNumber());

        logger.info("Savings account {} registered successfully — Aadhar: {}",
                generatedAccNum, request.getAadharNumber());

        return new OpenAccountResponse(request);
    }

    //
    // PRIVATE HELPERS
    //

    /** Ensures the applicant is at least 18 years old based on their date of birth. */
    private boolean verifyMinimumAge(LocalDate dob) throws InvalidAgeException {
        Period agePeriod = Period.between(dob, LocalDate.now());
        if (agePeriod.getYears() < 18) {
            logger.warn("Age check FAILED — DOB: {}, Computed age: {} year(s) (minimum: 18)",
                    dob, agePeriod.getYears());
            throw new InvalidAgeException("Applicant must be at least 18 years old to open a savings account");
        }
        return true;
    }

    /** Throws AccountAlreadyExistsException if an active savings account already exists for this Aadhar. */
    private boolean rejectDuplicateSavingsAccount(String aadharNumber) throws AccountAlreadyExistsException {
        if (accountRepository.checkIfSavingsAccountExists(aadharNumber)) {
            logger.warn("Duplicate savings account detected for Aadhar: {} — request rejected", aadharNumber);
            throw new AccountAlreadyExistsException(
                    "An active savings account is already registered for this Aadhar number");
        }
        return false;
    }

    /** Throws BlacklistedAadharOrCompanyException if the Aadhar is on the blacklist. */
    private boolean validateAadharNotBlacklisted(String aadharNumber) throws BlacklistedAadharOrCompanyException {
        if (accountRepository.checkIfAadharIsBlacklisted(aadharNumber)) {
            logger.warn("Blacklisted Aadhar detected during account registration: {}", aadharNumber);
            throw new BlacklistedAadharOrCompanyException(
                    "This Aadhar number is flagged and cannot be used for account registration");
        }
        return false;
    }

    /** Contacts the external Aadhar API and throws InvalidAadharException if not verified. */
    private boolean verifyAadharViaRegistry(String aadharNumber) throws InvalidAadharException {
        if (!aadharApiService.checkIfAadharIsValid(aadharNumber)) {
            logger.error("External Aadhar registry rejected the number: {} — account creation aborted",
                    aadharNumber);
            throw new InvalidAadharException(
                    "Aadhar number could not be verified by the national registry");
        }
        return true;
    }

    /** Delegates account number generation to the repository. */
    private String assignNewAccountNumber() {
        return accountRepository.generateAccountNumber();
    }

    /** Constructs a SavingsAccount domain object from the provided request DTO. */
    private SavingsAccount buildSavingsAccount(OpenSavingsAccountDTO dto, String accountNumber) {
        return new SavingsAccount(
                accountNumber,
                dto.getName(),
                dto.getInitialAmount(),
                Privilege.valueOf(dto.getPrivilegeDTO().name()),
                dto.getPinNumber(),
                dto.getDateOfBirth(),
                Gender.valueOf(dto.getGenderDTO().name()),
                dto.getPhoneNumber(),
                dto.getAadharNumber());
    }

    /** Saves the account record in the repository. */
    private void persistAccount(SavingsAccount account) {
        accountRepository.storeAccountInformation(account);
    }

    /** Prints a confirmation message upon successful account creation. */
    private void printSuccessMessage(String accountNumber) {
        System.out.println("Savings Account [" + accountNumber + "] has been registered successfully.");
    }
}
