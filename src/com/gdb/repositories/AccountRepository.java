package com.gdb.repositories;

import java.util.Optional;

import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.models.Account;
import com.gdb.models.CurrentAccount;
import com.gdb.models.SavingsAccount;
import com.gdb.store.AccountStore;
import com.gdb.utils.AadharUtils;

/**
 * AccountRepository
 * Repository Class: It connects to the database
 * (Otherwise called DAO: Data Access Object)
 */
public class AccountRepository implements IAccountRepository {

    @Override
    public Account getAccountByAccountNumber(String accountNumber) throws AccountRecordNotFoundException {
        return AccountStore.accounts.stream()
                .filter(account -> account.getAccountNumber().equalsIgnoreCase(accountNumber))
                .findFirst()
                .orElseThrow(() -> new AccountRecordNotFoundException("Account record not found"));
    }

    @Override
    public boolean checkIfSavingsAccountExists(String aadharNumber) {
        String normalized = AadharUtils.normalizeAadhar(aadharNumber);
        return AccountStore.accounts.stream()
                .filter(account -> account instanceof SavingsAccount)
                .map(account -> (SavingsAccount) account)
                .anyMatch(sa -> sa.getAadharNumber().equals(normalized) && sa.isActive());
    }

    @Override
    public boolean checkIfCurrentAccountExists(String registrationNumber) {
        return AccountStore.accounts.stream()
                .filter(account -> account instanceof CurrentAccount)
                .map(account -> (CurrentAccount) account)
                .anyMatch(ca -> ca.getRegistrationNumber().equals(registrationNumber) && ca.isActive());
    }

    @Override
    public boolean checkIfAadharIsBlacklisted(String aadharNumber) {
        String normalized = AadharUtils.normalizeAadhar(aadharNumber);

        return AccountStore.blackListedAccounts.stream()
                .filter(account -> account instanceof SavingsAccount)
                .map(account -> (SavingsAccount) account)
                .anyMatch(sa -> sa.getAadharNumber().equals(normalized));
    }

    @Override
    public boolean checkIfCompanyIsBlacklisted(String registrationNumber) {
        if (registrationNumber == null)
            return false;

        return AccountStore.blackListedAccounts.stream()
                .filter(account -> account instanceof CurrentAccount)
                .map(account -> (CurrentAccount) account)
                .anyMatch(ca -> ca.getRegistrationNumber().equals(registrationNumber));
    }

    @Override
    public String generateAccountNumber() {
        return AccountStore.getNextAccountNumber();
    }

    @Override
    public boolean storeAccountInformation(Account account) {
        return AccountStore.accounts.add(account);
    }
}
