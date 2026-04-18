package com.gdb.repositories;

import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.store.AccountStore;

/**
 * TransactionRepository
 */
public class TransactionRepository implements ITransactionRepository {

    @Override
    public double withdrawAmount(int id, double withdrawAmount) throws AccountRecordNotFoundException {

        var fetchedAccount = AccountStore.accounts.stream()
                .filter(account -> id == account.getId())
                .findFirst()
                .orElseThrow(() -> new AccountRecordNotFoundException("Account Not Found"));

        double newBalance = fetchedAccount.getBalance() - withdrawAmount;
        fetchedAccount.setBalance(newBalance);
        return newBalance;
    }

    @Override
    public double transferAmount(int fromId, int toId, double transferAmount) throws AccountRecordNotFoundException {
        var fromAccount = AccountStore.accounts.stream()
                .filter(account -> fromId == account.getId())
                .findFirst()
                .orElseThrow(() -> new AccountRecordNotFoundException("Account Not Found"));

        var toAccount = AccountStore.accounts.stream()
                .filter(account -> toId == account.getId())
                .findFirst()
                .orElseThrow(() -> new AccountRecordNotFoundException("Account Not Found"));

        fromAccount.setBalance(fromAccount.getBalance() - transferAmount);
        toAccount.setBalance(toAccount.getBalance() + transferAmount);

        return fromAccount.getBalance();
    }
}
