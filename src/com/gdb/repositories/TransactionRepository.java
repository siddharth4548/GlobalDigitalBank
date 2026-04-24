package com.gdb.repositories;

import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.store.AccountStore;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * TransactionRepository
 */
public class TransactionRepository implements ITransactionRepository {

    private static final Logger logger = LogManager.getLogger(TransactionRepository.class);

    @Override
    public double withdrawAmount(int id, double withdrawAmount) throws AccountRecordNotFoundException {
        logger.trace("withdrawAmount() called - Account ID: {}, Amount: {}", id, withdrawAmount);

        var fetchedAccount = AccountStore.accounts.stream()
                .filter(account -> id == account.getId())
                .findFirst()
                .orElseThrow(() -> {
                    logger.warn("Account not found for ID: {} during withdrawal", id);
                    return new AccountRecordNotFoundException("Account Not Found");
                });

        double newBalance = fetchedAccount.getBalance() - withdrawAmount;
        fetchedAccount.setBalance(newBalance);
        logger.trace("Balance updated - Account ID: {}, Old Balance: {}, Withdrawn: {}, New Balance: {}",
                id, (newBalance + withdrawAmount), withdrawAmount, newBalance);
        return newBalance;
    }

    @Override
    public double transferAmount(int fromId, int toId, double transferAmount) throws AccountRecordNotFoundException {
        logger.trace("transferAmount() called - From ID: {}, To ID: {}, Amount: {}", fromId, toId, transferAmount);

        var fromAccount = AccountStore.accounts.stream()
                .filter(account -> fromId == account.getId())
                .findFirst()
                .orElseThrow(() -> {
                    logger.warn("fromAccount not found for ID: {} during transfer", fromId);
                    return new AccountRecordNotFoundException("Account Not Found");
                });

        var toAccount = AccountStore.accounts.stream()
                .filter(account -> toId == account.getId())
                .findFirst()
                .orElseThrow(() -> {
                    logger.warn("toAccount not found for ID: {} during transfer", toId);
                    return new AccountRecordNotFoundException("Account Not Found");
                });

        fromAccount.setBalance(fromAccount.getBalance() - transferAmount);
        toAccount.setBalance(toAccount.getBalance() + transferAmount);
        logger.trace("Transfer complete - From ID: {} New Balance: {}, To ID: {} New Balance: {}",
                fromId, fromAccount.getBalance(), toId, toAccount.getBalance());

        return fromAccount.getBalance();
    }

    @Override
    public double depositAmount(int id, double depositAmount) throws AccountRecordNotFoundException {
        logger.trace("depositAmount() called - Account ID: {}, Amount: {}", id, depositAmount);

        var fetchedAccount = AccountStore.accounts.stream()
                .filter(account -> id == account.getId())
                .findFirst()
                .orElseThrow(() -> {
                    logger.warn("Account not found for ID: {} during deposit", id);
                    return new AccountRecordNotFoundException("Account Not Found");
                });

        double newBalance = fetchedAccount.getBalance() + depositAmount;
        fetchedAccount.setBalance(newBalance);
        logger.trace("Balance updated - Account ID: {}, Old Balance: {}, Deposited: {}, New Balance: {}",
                id, (newBalance - depositAmount), depositAmount, newBalance);
        return newBalance;
    }
}
