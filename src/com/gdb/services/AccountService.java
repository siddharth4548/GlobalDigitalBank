package com.gdb.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

import com.gdb.apis.integrations.IAadharApiService;
import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.BlacklistedAadharOrCompanyException;
import com.gdb.exceptions.InvalidAadharException;
import com.gdb.exceptions.InvalidAgeException;
import com.gdb.models.*;
import com.gdb.repositories.IAccountRepository;
import com.gdb.responses.OpenAccountResponse;
import com.gdb.responses.OpenCurrentAccountResponse;
import com.gdb.responses.OpenSavingsAccountResponse;

/**
 * AccountService
 * Control Class: Has logic
 */
public class AccountService implements IAccountService {
    private IAccountRepository accountRepository;
    private IAadharApiService aadharApiService;

    public AccountService(IAccountRepository accountRepository, IAadharApiService aadharApiService) {
        this.accountRepository = accountRepository;
        this.aadharApiService = aadharApiService;
    }

    @Override
    public OpenAccountResponse openAccount(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException {
        /*
         * 1. Check if it is Savings or Current account.
         * 2. if savings account
         * 2.1 Check if age is greater than 18 (if not throw exception back)
         * 2.2 Check if account exists based on aadhar number.
         * 2.2.1 Check if account exists and active or not.
         * 2.3 Check if aadhar number is blacklisted.
         * 2.4 Check if the aadhar number is valid by contacting the API.
         * 2.5 Generate a new account number
         * 2.6 Activate the account and Set the activated date to current date
         * 2.7 Store Account data in the database as an activated account.
         * 2.8 Log the transaction into a file.
         * 2.9 Return the account information with account number generated to the user
         * 
         * 3.1 Check if account exists based on Company registration number.
         * 3.1.1 Check if account exists and active or not.
         * 3.2 Check if company registration number is blacklisted.
         * 3.3 Check if the company registration number is valid by contacting the API.
         * 3.4 Generate a new account number.
         * 3.5 Activate the account and Set the activated date to current date
         * 3.6 Store Account data in the database as an activated account.
         * 3.7 Log the transaction into a file.
         * 3.8 Return the account information with account number generated to the user
         */

        if (openAccountDTO instanceof OpenSavingsAccountDTO) {
            var savingsAccountDto = (OpenSavingsAccountDTO) openAccountDTO;

            // 2.1 Check if age is greater than 18
            if (!checkAge(savingsAccountDto.getDateOfBirth())) {
                throw new InvalidAgeException("Age must be greater than 18");
            }

            // 2.2 & 2.2.1 Check if account exists and active
            if (accountRepository.checkIfSavingsAccountExists(savingsAccountDto.getAadharNumber())) {
                throw new AccountAlreadyExistsException("Active savings account already exists for this Aadhar.");
            }

            // 2.3 Check if aadhar number is blacklisted
            if (accountRepository.checkIfAadharIsBlacklisted(savingsAccountDto.getAadharNumber())) {
                throw new BlacklistedAadharOrCompanyException("Aadhar number is blacklisted.");
            }

            // 2.4 Check if the aadhar number is valid by contacting the API
            if (!aadharApiService.checkIfAadharIsValid(savingsAccountDto.getAadharNumber())) {
                throw new InvalidAadharException("Invalid Aadhar number according to API.");
            }

            // 2.5 Generate a new account number
            String accountNumber = accountRepository.generateAccountNumber();

            // 2.6 Create and Activate the account
            SavingsAccount sa = new SavingsAccount(
                    accountNumber,
                    savingsAccountDto.getName(),
                    savingsAccountDto.getInitialAmount(),
                    Privilege.valueOf(savingsAccountDto.getPrivilegeDTO().name()),
                    savingsAccountDto.getPinNumber(),
                    savingsAccountDto.getDateOfBirth(),
                    Gender.valueOf(savingsAccountDto.getGenderDTO().name()),
                    savingsAccountDto.getPhoneNumber(),
                    savingsAccountDto.getAadharNumber());
            sa.setActive(true);
            sa.setActivatedDate(LocalDateTime.now());

            // 2.7 Store Account data in the database
            accountRepository.storeAccountInformation(sa);

            // 2.8 Log transaction (omitted for now)
            System.out.println("Savings Account " + sa.getAccountNumber() + " created successfully.");

            // 2.9 Return the response DTO
            return new OpenSavingsAccountResponse(
                    sa.getAccountNumber(),
                    sa.getName(),
                    sa.getPhoneNumber(),
                    savingsAccountDto.getGenderDTO(),
                    sa.getDateOfBirth(),
                    sa.getAadharNumber(),
                    sa.getBalance(),
                    savingsAccountDto.getPrivilegeDTO(),
                    sa.getPinNumber());

        } else if (openAccountDTO instanceof OpenCurrentAccountDTO) {
            var currentAccountDto = (OpenCurrentAccountDTO) openAccountDTO;

            // 3.1 & 3.1.1 Check if account exists and active
            if (accountRepository.checkIfCurrentAccountExists(currentAccountDto.getRegistrationNumber())) {
                throw new AccountAlreadyExistsException(
                        "Active current account already exists for this registration number.");
            }

            // 3.2 Check if company registration number is blacklisted
            if (accountRepository.checkIfCompanyIsBlacklisted(currentAccountDto.getRegistrationNumber())) {
                throw new BlacklistedAadharOrCompanyException("Company registration number is blacklisted.");
            }

            // 3.4 Generate a new account number
            String accountNumber = accountRepository.generateAccountNumber();

            // 3.5 Create and Activate the account
            CurrentAccount ca = new CurrentAccount(
                    accountNumber,
                    currentAccountDto.getName(),
                    currentAccountDto.getInitialAmount(),
                    Privilege.valueOf(currentAccountDto.getPrivilegeDTO().name()),
                    currentAccountDto.getPinNumber(),
                    currentAccountDto.getCompanyName(),
                    currentAccountDto.getWebsiteURL(),
                    currentAccountDto.getRegistrationNumber());
            ca.setActive(true);
            ca.setActivatedDate(LocalDateTime.now());

            // 3.6 Store Account data in the database
            accountRepository.storeAccountInformation(ca);

            // 3.7 Log transaction (omitted for now)
            System.out.println("Current Account " + ca.getAccountNumber() + " created successfully.");

            // 3.8 Return the response DTO
            return new OpenCurrentAccountResponse(
                    ca.getAccountNumber(),
                    ca.getName(),
                    currentAccountDto.getPrivilegeDTO(),
                    ca.getPinNumber(),
                    ca.getBalance(),
                    ca.getCompanyName(),
                    ca.getWebsiteURL(),
                    ca.getRegistrationNumber());
        }

        return null;
    }

    private boolean checkAge(LocalDate dob) {
        Period p = Period.between(dob, LocalDate.now());
        return p.getYears() >= 18;
    }
}
