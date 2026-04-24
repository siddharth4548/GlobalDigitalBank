package com.gdb.repositories;

import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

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
 * Data Access Object (DAO) that provides query methods over the in-memory AccountStore.
 * All queries are implemented using the Java Stream API with filter and lambda expressions.
 * This class acts as the bridge between the service layer and the underlying data store.
 */
public class AccountRepository implements IAccountRepository {

    private static final Logger logger = LogManager.getLogger(AccountRepository.class);

    @Override
    public Account getAccountByAccountNumber(String accountNumber) throws AccountRecordNotFoundException {
        logger.trace("Searching account store for account number: {}", accountNumber);
        return AccountStore.accounts.stream()
                .filter(entry -> entry.getAccountNumber().equalsIgnoreCase(accountNumber))
                .findFirst()
                .orElseThrow(() -> {
                    logger.warn("No account record found for account number: {}", accountNumber);
                    return new AccountRecordNotFoundException("Not found");
                });
    }

    @Override
    public boolean checkIfSavingsAccountExists(String aadharNumber) {
        logger.trace("Scanning store for an active savings account linked to Aadhar: {}", aadharNumber);
        String normalizedAadhar = AadharUtils.normalizeAadhar(aadharNumber);
        return AccountStore.accounts.stream()
                .filter(entry -> entry instanceof SavingsAccount)
                .map(entry -> (SavingsAccount) entry)
                .anyMatch(sa -> sa.getAadharNumber().equals(normalizedAadhar) && sa.isActive());
    }

    @Override
    public boolean checkIfCurrentAccountExists(String registrationNumber) {
        logger.trace("Scanning store for an active current account with Reg#: {}", registrationNumber);
        return AccountStore.accounts.stream()
                .filter(entry -> entry instanceof CurrentAccount)
                .map(entry -> (CurrentAccount) entry)
                .anyMatch(ca -> ca.getRegistrationNumber().equals(registrationNumber) && ca.isActive());
    }

    @Override
    public boolean checkIfAadharIsBlacklisted(String aadharNumber) {
        logger.trace("Checking blacklist registry for Aadhar: {}", aadharNumber);
        String normalizedAadhar = AadharUtils.normalizeAadhar(aadharNumber);
        return AccountStore.blackListedAccounts.stream()
                .filter(entry -> entry instanceof SavingsAccount)
                .map(entry -> (SavingsAccount) entry)
                .anyMatch(sa -> sa.getAadharNumber().equals(normalizedAadhar));
    }

    @Override
    public boolean checkIfCompanyIsBlacklisted(String registrationNumber) {
        logger.trace("Checking blacklist registry for company Reg#: {}", registrationNumber);
        if (registrationNumber == null)
            return false;
        return AccountStore.blackListedAccounts.stream()
                .filter(entry -> entry instanceof CurrentAccount)
                .map(entry -> (CurrentAccount) entry)
                .anyMatch(ca -> ca.getRegistrationNumber().equals(registrationNumber));
    }

    @Override
    public String generateAccountNumber() {
        String newAccNum = AccountStore.getNextAccountNumber();
        logger.trace("New account number issued: {}", newAccNum);
        return newAccNum;
    }

    @Override
    public boolean storeAccountInformation(Account account) {
        logger.trace("Persisting account {} to the AccountStore", account.getAccountNumber());
        return AccountStore.accounts.add(account);
    }

    @Override
    public List<Account> getAllAccounts() {
        return new ArrayList<>(AccountStore.accounts);
    }
}
