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

public class AccountServiceSavingsImpl implements IAccountServiceImpl {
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

        // Check if age is greater than 18
        checkAge(savingsAccountDto.getDateOfBirth());

        // Check if account exists and active
        checkIfSavingsAccountExists(savingsAccountDto.getAadharNumber());

        // Check if aadhar number is blacklisted
        checkIfAadharIsBlacklisted(savingsAccountDto.getAadharNumber());

        // Check if the aadhar number is valid by contacting the API
        checkIfAadharIsValidWithApi(savingsAccountDto.getAadharNumber());

        // Generate a new account number
        String accountNumber = generateAccountNumber();
        savingsAccountDto.setAccountNumber(accountNumber);

        // Create and Activate the account
        SavingsAccount sa = createSavingsAccount(savingsAccountDto, accountNumber);
        sa.setActive(true);
        sa.setActivatedDate(LocalDateTime.now());

        // Store Account data in the database
        storeAccountInformation(sa);

        // Log transaction
        logAccountCreation(sa.getAccountNumber());

        // Return the response DTO
        return new OpenAccountResponse(savingsAccountDto);
    }

    //
    // PRIVATE METHODS
    //
    private boolean checkAge(LocalDate dob) throws InvalidAgeException {
        Period p = Period.between(dob, LocalDate.now());
        if (p.getYears() < 18) {
            throw new InvalidAgeException("Age must be greater than 18");
        }
        return true;
    }

    private boolean checkIfSavingsAccountExists(String aadharNumber) throws AccountAlreadyExistsException {
        if (accountRepository.checkIfSavingsAccountExists(aadharNumber)) {
            throw new AccountAlreadyExistsException("Active savings account already exists for this Aadhar.");
        }
        return false;
    }

    private boolean checkIfAadharIsBlacklisted(String aadharNumber) throws BlacklistedAadharOrCompanyException {
        if (accountRepository.checkIfAadharIsBlacklisted(aadharNumber)) {
            throw new BlacklistedAadharOrCompanyException("Aadhar number is blacklisted.");
        }
        return false;
    }

    private boolean checkIfAadharIsValidWithApi(String aadharNumber) throws InvalidAadharException {
        if (!aadharApiService.checkIfAadharIsValid(aadharNumber)) {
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
