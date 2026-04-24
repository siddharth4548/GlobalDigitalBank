package com.gdb.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

import com.gdb.models.FundTransfer;
import com.gdb.models.Transaction;
import com.gdb.models.TransactionType;
import com.gdb.store.TransactionLogStore;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * TransactionLogService
 */
public class TransactionLogService {

    private static final Logger logger = LogManager.getLogger(TransactionLogService.class);

    public void logTransfer(FundTransfer transfer, double fromBalanceAfter, double toBalanceAfter) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate date = now.toLocalDate();

        logger.trace("Logging TRANSFER_OUT for account: {} | Amount: {} | To: {} | Via: {}",
                transfer.getFromAccount().getAccountNumber(), transfer.getTransferAmount(),
                transfer.getToAccount().getAccountNumber(), transfer.getTransferMode());

        // FromAccount's Record
        Transaction out = new Transaction(
                TransactionType.TRANSFER_OUT,
                transfer.getTransferAmount(),
                fromBalanceAfter,
                now,
                "Transfer to " + transfer.getToAccount().getAccountNumber() + " via " + transfer.getTransferMode());
        addEntry(transfer.getFromAccount().getAccountNumber(), date, TransactionType.TRANSFER_OUT, out);

        logger.trace("Logging TRANSFER_IN for account: {} | Amount: {} | From: {} | Via: {}",
                transfer.getToAccount().getAccountNumber(), transfer.getTransferAmount(),
                transfer.getFromAccount().getAccountNumber(), transfer.getTransferMode());

        // ToAccount's Record
        Transaction in = new Transaction(
                TransactionType.TRANSFER_IN,
                transfer.getTransferAmount(),
                toBalanceAfter,
                now,
                "Transfer from " + transfer.getFromAccount().getAccountNumber() + " via " + transfer.getTransferMode());
        addEntry(transfer.getToAccount().getAccountNumber(), date, TransactionType.TRANSFER_IN, in);
    }

    public void logWithdraw(String accountNum, double amount, double newBalance) {
        logger.trace("Logging WITHDRAW for account: {} | Amount: {} | New Balance: {}", accountNum, amount, newBalance);
        LocalDateTime now = LocalDateTime.now();
        Transaction t = new Transaction(TransactionType.WITHDRAW, amount, newBalance, now, "Cash withdrawal");
        addEntry(accountNum, now.toLocalDate(), TransactionType.WITHDRAW, t);
    }

    public double getDailyTransferTotal(String accountNum, LocalDate date) {
        logger.trace("getDailyTransferTotal() - Account: {}, Date: {}", accountNum, date);
        var accountLogs = TransactionLogStore.logs.get(accountNum);
        if (accountLogs == null)
            return 0.0;

        var dateLogs = accountLogs.get(date);
        if (dateLogs == null)
            return 0.0;

        var transferOutLogs = dateLogs.get(TransactionType.TRANSFER_OUT);
        if (transferOutLogs == null)
            return 0.0;

        double total = transferOutLogs.stream()
                .mapToDouble(Transaction::getAmount)
                .sum();
        logger.trace("Daily transfer total for account {} on {}: {}", accountNum, date, total);
        return total;
    }

    public void logDeposit(String accountNum, double amount, double newBalance) {
        logger.trace("Logging DEPOSIT for account: {} | Amount: {} | New Balance: {}", accountNum, amount, newBalance);
        LocalDateTime now = LocalDateTime.now();
        Transaction t = new Transaction(TransactionType.DEPOSIT, amount, newBalance, now, "Cash deposit");
        addEntry(accountNum, now.toLocalDate(), TransactionType.DEPOSIT, t);
    }

    public List<Transaction> getAllTransactions(String accountNum) {
        logger.trace("getAllTransactions() called for account: {}", accountNum);
        var accountLogs = TransactionLogStore.logs.get(accountNum);
        if (accountLogs == null) {
            return new ArrayList<>();
        }

        List<Transaction> allTransactions = new ArrayList<>();
        
        // Flatten the Map<LocalDate, Map<TransactionType, List<Transaction>>> structure
        for (var dateMap : accountLogs.values()) {
            for (var typeMap : dateMap.values()) {
                allTransactions.addAll(typeMap);
            }
        }

        // Sort by timestamp descending (newest first)
        allTransactions.sort((t1, t2) -> t2.getTimestamp().compareTo(t1.getTimestamp()));
        return allTransactions;
    }

    private void addEntry(String accountNum, LocalDate date, TransactionType type, Transaction transaction) {
        TransactionLogStore.logs
                .computeIfAbsent(accountNum, k -> new HashMap<>())
                .computeIfAbsent(date, k -> new HashMap<>())
                .computeIfAbsent(type, k -> new ArrayList<>())
                .add(transaction);
    }
}
