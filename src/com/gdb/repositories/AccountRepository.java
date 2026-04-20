package com.gdb.repositories;

import java.util.Optional;

import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.models.Account;
import com.gdb.models.CurrentAccount;
import com.gdb.models.SavingsAccount;
import com.gdb.store.AccountStore;
import com.gdb.utils.AadharUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * AccountRepository
 * Repository Class: It connects to the database
 * (Otherwise called DAO: Data Access Object)
 */
public class AccountRepository implements IAccountRepository {

    private static final Logger logger = LogManager.getLogger(AccountRepository.class);

    @Override
    public Account getAccountByAccountNumber(String accountNumber) throws AccountRecordNotFoundException {
        logger.trace("Querying account by account number: {}", accountNumber);
        return AccountStore.accounts.stream()
                .filter(account -> account.getAccountNumber().equalsIgnoreCase(accountNumber))
                .findFirst()
                .orElseThrow(() -> {
                    logger.warn("Account not found for account number: {}", accountNumber);
                    return new AccountRecordNotFoundException("Account record not found");
                });
    }

    @Override
    public boolean checkIfSavingsAccountExists(String aadharNumber) {
        logger.trace("Checking if active savings account exists for Aadhar: {}", aadharNumber);
        String normalized = AadharUtils.normalizeAadhar(aadharNumber);
        return AccountStore.accounts.stream()
                .filter(account -> account instanceof SavingsAccount)
                .map(account -> (SavingsAccount) account)
                .anyMatch(sa -> sa.getAadharNumber().equals(normalized) && sa.isActive());
    }

    @Override
    public boolean checkIfCurrentAccountExists(String registrationNumber) {
        logger.trace("Checking if active current account exists for Reg#: {}", registrationNumber);
        return AccountStore.accounts.stream()
                .filter(account -> account instanceof CurrentAccount)
                .map(account -> (CurrentAccount) account)
                .anyMatch(ca -> ca.getRegistrationNumber().equals(registrationNumber) && ca.isActive());
    }

    @Override
    public boolean checkIfAadharIsBlacklisted(String aadharNumber) {
        logger.trace("Checking blacklist for Aadhar: {}", aadharNumber);
        String normalized = AadharUtils.normalizeAadhar(aadharNumber);

        return AccountStore.blackListedAccounts.stream()
                .filter(account -> account instanceof SavingsAccount)
                .map(account -> (SavingsAccount) account)
                .anyMatch(sa -> sa.getAadharNumber().equals(normalized));
    }

    @Override
    public boolean checkIfCompanyIsBlacklisted(String registrationNumber) {
        logger.trace("Checking blacklist for company Reg#: {}", registrationNumber);
        if (registrationNumber == null)
            return false;

        return AccountStore.blackListedAccounts.stream()
                .filter(account -> account instanceof CurrentAccount)
                .map(account -> (CurrentAccount) account)
                .anyMatch(ca -> ca.getRegistrationNumber().equals(registrationNumber));
    }

    @Override
    public String generateAccountNumber() {
        String accNum = AccountStore.getNextAccountNumber();
        logger.trace("Generated new account number: {}", accNum);
        return accNum;
    }

    @Override
    public boolean storeAccountInformation(Account account) {
        logger.trace("Storing account {} in AccountStore", account.getAccountNumber());
        return AccountStore.accounts.add(account);
    }
}
