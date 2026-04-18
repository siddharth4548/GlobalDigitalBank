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

public class AccountServiceCurrentImpl implements IAccountServiceImpl {
    private IAccountRepository accountRepository;

    public AccountServiceCurrentImpl(IAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public OpenAccountResponse open(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException {

        OpenCurrentAccountDTO currentAccountDto = (OpenCurrentAccountDTO) openAccountDTO;

        // Check if account exists and active
        checkIfCurrentAccountExists(currentAccountDto.getRegistrationNumber());

        // Check if company registration number is blacklisted
        checkIfCompanyIsBlacklisted(currentAccountDto.getRegistrationNumber());

        // Generate a new account number
        String accountNumber = generateAccountNumber();
        currentAccountDto.setAccountNumber(accountNumber);

        // Create and Activate the account
        CurrentAccount ca = createCurrentAccount(currentAccountDto, accountNumber);
        ca.setActive(true);
        ca.setActivatedDate(LocalDateTime.now());

        // Store Account data in the database
        storeAccountInformation(ca);

        // Log transaction
        logAccountCreation(ca.getAccountNumber());

        // Return the response DTO
        return new OpenAccountResponse(currentAccountDto);
    }

    //
    // PRIVATE METHODS
    //

    private boolean checkIfCurrentAccountExists(String registrationNumber) throws AccountAlreadyExistsException {
        if (accountRepository.checkIfCurrentAccountExists(registrationNumber)) {
            throw new AccountAlreadyExistsException(
                    "Active current account already exists for this registration number.");
        }
        return false;
    }

    private boolean checkIfCompanyIsBlacklisted(String registrationNumber) throws BlacklistedAadharOrCompanyException {
        if (accountRepository.checkIfCompanyIsBlacklisted(registrationNumber)) {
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
