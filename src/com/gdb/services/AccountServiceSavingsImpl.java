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

        OpenSavingsAccountDTO savingsAccountDto = (OpenSavingsAccountDTO) openAccountDTO;

        logger.info("Opening savings account request received for Aadhar: {}", savingsAccountDto.getAadharNumber());

        // Check if age is greater than 18
        logger.trace("Step 1: Checking age for DOB: {}", savingsAccountDto.getDateOfBirth());
        checkAge(savingsAccountDto.getDateOfBirth());
        logger.trace("Step 1 PASSED: Age check cleared");

        // Check if account exists and active
        logger.trace("Step 2: Checking for existing savings account with Aadhar: {}", savingsAccountDto.getAadharNumber());
        checkIfSavingsAccountExists(savingsAccountDto.getAadharNumber());
        logger.trace("Step 2 PASSED: No existing active account found");

        // Check if aadhar number is blacklisted
        logger.trace("Step 3: Checking if Aadhar is blacklisted: {}", savingsAccountDto.getAadharNumber());
        checkIfAadharIsBlacklisted(savingsAccountDto.getAadharNumber());
        logger.trace("Step 3 PASSED: Aadhar is not blacklisted");

        // Check if the aadhar number is valid by contacting the API
        logger.info("Step 4: Calling external Aadhar API to validate: {}", savingsAccountDto.getAadharNumber());
        checkIfAadharIsValidWithApi(savingsAccountDto.getAadharNumber());
        logger.trace("Step 4 PASSED: Aadhar validated by external API");

        // Generate a new account number
        String accountNumber = generateAccountNumber();
        savingsAccountDto.setAccountNumber(accountNumber);
        logger.trace("Step 5: Generated account number: {}", accountNumber);

        // Create and Activate the account
        SavingsAccount sa = createSavingsAccount(savingsAccountDto, accountNumber);
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now());
        logger.trace("Step 6: SavingsAccount object created and set to ACTIVE");

        // Store Account data in the database
        storeAccountInformation(sa);
        logger.trace("Step 7: Account stored in repository");

        // Log transaction
        logAccountCreation(sa.getAccountNumber());

        logger.info("Savings account {} opened successfully for Aadhar: {}", accountNumber, savingsAccountDto.getAadharNumber());

        // Return the response DTO
        return new OpenAccountResponse(savingsAccountDto);
    }

    //
    // PRIVATE METHODS
    //
    private boolean checkAge(LocalDate dob) throws InvalidAgeException {
        Period p = Period.between(dob, LocalDate.now());
        if (p.getYears() < 18) {
            logger.warn("Age check FAILED - DOB: {}, Calculated age: {} years (minimum required: 18)", dob, p.getYears());
            throw new InvalidAgeException("Age must be greater than 18");
        }
        return true;
    }

    private boolean checkIfSavingsAccountExists(String aadharNumber) throws AccountAlreadyExistsException {
        if (accountRepository.checkIfSavingsAccountExists(aadharNumber)) {
            logger.warn("Account already exists for Aadhar: {} - rejecting duplicate account request", aadharNumber);
            throw new AccountAlreadyExistsException("Active savings account already exists for this Aadhar.");
        }
        return false;
    }

    private boolean checkIfAadharIsBlacklisted(String aadharNumber) throws BlacklistedAadharOrCompanyException {
        if (accountRepository.checkIfAadharIsBlacklisted(aadharNumber)) {
            logger.warn("Blacklisted Aadhar attempted account opening: {}", aadharNumber);
            throw new BlacklistedAadharOrCompanyException("Aadhar number is blacklisted.");
        }
        return false;
    }

    private boolean checkIfAadharIsValidWithApi(String aadharNumber) throws InvalidAadharException {
        if (!aadharApiService.checkIfAadharIsValid(aadharNumber)) {
            logger.error("Aadhar API validation FAILED for number: {} - account opening aborted", aadharNumber);
            throw new InvalidAadharException("Invalid Aadhar number according to API.");
        }
        return true;
    }

    private String generateAccountNumber() {
        return accountRepository.generateAccountNumber();
    }

    private SavingsAccount createSavingsAccount(OpenSavingsAccountDTO dto, String accountNumber) {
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

    private void storeAccountInformation(SavingsAccount account) {
        accountRepository.storeAccountInformation(account);
    }

    private void logAccountCreation(String accountNumber) {
        System.out.println("Savings Account " + accountNumber + " created successfully.");
    }
}
