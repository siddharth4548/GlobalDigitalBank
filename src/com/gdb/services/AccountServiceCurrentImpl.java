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

public class AccountServiceCurrentImpl implements IAccountServiceImpl {

    private static final Logger logger = LogManager.getLogger(AccountServiceCurrentImpl.class);

    private IAccountRepository accountRepository;

    public AccountServiceCurrentImpl(IAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public OpenAccountResponse open(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException {

        OpenCurrentAccountDTO currentAccountDto = (OpenCurrentAccountDTO) openAccountDTO;

        logger.info("Opening current account request for company: {} (Reg#: {})",
                currentAccountDto.getCompanyName(), currentAccountDto.getRegistrationNumber());

        // Check if account exists and active
        logger.trace("Step 1: Checking for existing current account with Reg#: {}", currentAccountDto.getRegistrationNumber());
        checkIfCurrentAccountExists(currentAccountDto.getRegistrationNumber());
        logger.trace("Step 1 PASSED: No existing active current account");

        // Check if company registration number is blacklisted
        logger.trace("Step 2: Checking if company Reg# is blacklisted: {}", currentAccountDto.getRegistrationNumber());
        checkIfCompanyIsBlacklisted(currentAccountDto.getRegistrationNumber());
        logger.trace("Step 2 PASSED: Company is not blacklisted");

        // Generate a new account number
        String accountNumber = generateAccountNumber();
        currentAccountDto.setAccountNumber(accountNumber);
        logger.trace("Step 3: Generated account number: {}", accountNumber);

        // Create and Activate the account
        CurrentAccount ca = createCurrentAccount(currentAccountDto, accountNumber);
        ca.setActive(true);
        ca.setActivatedDate(LocalDateTime.now());
        logger.trace("Step 4: CurrentAccount object created and set to ACTIVE");

        // Store Account data in the database
        storeAccountInformation(ca);
        logger.trace("Step 5: Account stored in repository");

        // Log transaction
        logAccountCreation(ca.getAccountNumber());

        logger.info("Current account {} opened successfully for company: {}",
                accountNumber, currentAccountDto.getCompanyName());

        // Return the response DTO
        return new OpenAccountResponse(currentAccountDto);
    }

    //
    // PRIVATE METHODS
    //

    private boolean checkIfCurrentAccountExists(String registrationNumber) throws AccountAlreadyExistsException {
        if (accountRepository.checkIfCurrentAccountExists(registrationNumber)) {
            logger.warn("Current account already exists for Reg#: {} - rejecting duplicate", registrationNumber);
            throw new AccountAlreadyExistsException(
                    "Active current account already exists for this registration number.");
        }
        return false;
    }

    private boolean checkIfCompanyIsBlacklisted(String registrationNumber) throws BlacklistedAadharOrCompanyException {
        if (accountRepository.checkIfCompanyIsBlacklisted(registrationNumber)) {
            logger.warn("Blacklisted company attempted account opening - Reg#: {}", registrationNumber);
            throw new BlacklistedAadharOrCompanyException("Company registration number is blacklisted.");
        }
        return false;
    }

    private String generateAccountNumber() {
        return accountRepository.generateAccountNumber();
    }

    private CurrentAccount createCurrentAccount(OpenCurrentAccountDTO dto, String accountNumber) {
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

    private void storeAccountInformation(CurrentAccount account) {
        accountRepository.storeAccountInformation(account);
    }

    private void logAccountCreation(String accountNumber) {
        System.out.println("Current Account " + accountNumber + " created successfully.");
    }
}
