package com.gdb.services;

import java.time.LocalDate;

import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.TransferModeDTO;
import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.DepositDTO;
import com.gdb.dtos.CloseAccountDTO;
import com.gdb.dtos.ViewTransactionsDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.dtos.responses.DepositResponse;
import com.gdb.dtos.responses.CloseAccountResponse;
import com.gdb.dtos.responses.ViewTransactionsResponse;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.AccountNotActiveException;
import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.exceptions.DailyTransferLimitExceededException;
import com.gdb.exceptions.IncorrectPinNumberException;
import com.gdb.exceptions.InsufficientFundsException;
import com.gdb.models.Account;
import com.gdb.models.FundTransfer;
import com.gdb.models.Privilege;
import com.gdb.models.TransferMode;
import com.gdb.repositories.IAccountRepository;
import com.gdb.repositories.ITransactionRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * TransactionService
 * Handles all transactional operations — fund transfer and withdrawal.
 * Applies business rules such as PIN verification, balance checks,
 * privilege-based daily limits, and minimum balance warnings.
 */
public class TransactionService implements ITransactionService {

    private static final Logger logger = LogManager.getLogger(TransactionService.class);

    private IAccountRepository accountRepository;
    private ITransactionRepository transactionRepository;
    private TransactionLogService transactionLogService;

    public TransactionService(IAccountRepository accountRepository, ITransactionRepository transactionRepository,
            TransactionLogService transactionLogService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.transactionLogService = transactionLogService;
    }

    @Override
    public TransferResponse transfer(TransferDTO dto)
            throws AccountRecordNotFoundException, AccountNotActiveException, IncorrectPinNumberException,
            InsufficientFundsException, DailyTransferLimitExceededException {
        /*
         * Fund Transfer Business Rules:
         * 1. Both the sender and the receiver must exist and be active.
         * 2. PIN entered by the user must match the sender's stored PIN.
         * 3. Sender must have enough balance to cover the transfer amount.
         * 4. The transfer must not push the sender past their privilege-tier daily limit.
         * 5. If the resulting balance drops below the minimum, issue a warning.
         */

        try {
            logger.info("Fund transfer initiated — Sender: {}, Receiver: {}, Amount: {}, Mode: {}",
                    dto.getFromAccountNumber(), dto.getToAccountNumber(),
                    dto.getTransferAmount(), dto.getTransferMode());

            // Resolve and validate the sender account
            logger.trace("Looking up sender account: {}", dto.getFromAccountNumber());
            Account sender = lookupAccount(dto.getFromAccountNumber());
            ensureAccountActive(sender);
            logger.trace("Sender account {} confirmed ACTIVE", sender.getAccountNumber());

            // Resolve and validate the receiver account
            logger.trace("Looking up receiver account: {}", dto.getToAccountNumber());
            Account receiver = lookupAccount(dto.getToAccountNumber());
            ensureAccountActive(receiver);
            logger.trace("Receiver account {} confirmed ACTIVE", receiver.getAccountNumber());

            // Verify the PIN entered matches the sender's PIN on record
            logger.trace("Verifying PIN for sender account: {}", sender.getAccountNumber());
            validatePin(sender.getPinNumber(), dto.getPinNumber());
            logger.trace("PIN verification passed");

            // Confirm the sender holds sufficient funds for this operation
            logger.trace("Balance check — Available: {}, Requested: {}",
                    sender.getBalance(), dto.getTransferAmount());
            ensureSufficientBalance(sender.getBalance(), dto.getTransferAmount());
            logger.trace("Balance check passed — funds are sufficient");

            // Apply the daily transfer cap based on the sender's privilege tier
            logger.trace("Checking daily limit for account: {} (Tier: {})",
                    sender.getAccountNumber(), sender.getPrivilege());
            enforceDailyLimit(sender, dto.getTransferAmount(), LocalDate.now());
            logger.trace("Daily limit check passed");

            // Warn if the post-transfer balance will fall below the minimum threshold
            if (willBreachMinimumBalance(sender.getBalance(), dto.getTransferAmount(),
                    sender.getPrivilege())) {
                dto.setMinimumBalanceWarning(true);
                logger.warn("Post-transfer balance will breach minimum — Account: {}, Tier: {}, Resulting balance: {}",
                        sender.getAccountNumber(), sender.getPrivilege(),
                        (sender.getBalance() - dto.getTransferAmount()));
            }

            // Execute the transfer and record the updated balance
            double updatedBalance = executeFundTransfer(sender.getId(), receiver.getId(),
                    dto.getTransferAmount());
            dto.setNewBalance(updatedBalance);
            logger.info("Fund transfer SUCCESSFUL — Sender: {}, Receiver: {}, Amount: {}, Sender's New Balance: {}",
                    sender.getAccountNumber(), receiver.getAccountNumber(),
                    dto.getTransferAmount(), updatedBalance);

            // Persist a transaction log entry for audit purposes
            FundTransfer transferDetails = new FundTransfer(sender, receiver, dto.getTransferAmount(),
                    toTransferMode(dto.getTransferMode()));
            transactionLogService.logTransfer(transferDetails, sender.getBalance(), receiver.getBalance());
            logger.trace("Transfer record saved to transaction log");

            return new TransferResponse(dto);

        } catch (Exception e) {
            logger.error("Fund transfer FAILED — Sender: {}, Receiver: {}, Amount: {} | Cause: {}",
                    dto.getFromAccountNumber(), dto.getToAccountNumber(),
                    dto.getTransferAmount(), e.getMessage());
            System.out.println("Transaction Error: " + e.getMessage());
            throw e;
        }
    }

    @Override
    public WithdrawResponse withdraw(WithdrawDTO dto) throws AccountRecordNotFoundException,
            AccountAlreadyExistsException, IncorrectPinNumberException, InsufficientFundsException,
            AccountNotActiveException {
        /*
         * Withdrawal Business Rules:
         * 1. The account must exist and be in active status.
         * 2. The entered PIN must match the account's stored PIN.
         * 3. Requested amount must not exceed the current balance.
         * 4. If the resulting balance drops below the privilege-tier minimum, warn.
         */

        double updatedBalance;
        try {
            logger.info("Withdrawal initiated — Account: {}, Amount: {}",
                    dto.getAccountNumber(), dto.getWithdrawAmount());

            // Lookup the account record
            logger.trace("Resolving account: {}", dto.getAccountNumber());
            Account targetAccount = lookupAccount(dto.getAccountNumber());

            // Confirm account is in an active state
            ensureAccountActive(targetAccount);
            logger.trace("Account {} is ACTIVE", targetAccount.getAccountNumber());

            // Verify the PIN matches
            logger.trace("PIN check for account: {}", targetAccount.getAccountNumber());
            validatePin(targetAccount.getPinNumber(), dto.getPinNumber());
            logger.trace("PIN check passed");

            // Ensure enough balance exists
            logger.trace("Balance check — Available: {}, Withdrawal: {}",
                    targetAccount.getBalance(), dto.getWithdrawAmount());
            ensureSufficientBalance(targetAccount.getBalance(), dto.getWithdrawAmount());
            logger.trace("Balance is sufficient for withdrawal");

            // Raise a warning if balance will fall below minimum after this withdrawal
            if (willBreachMinimumBalance(targetAccount.getBalance(), dto.getWithdrawAmount(),
                    targetAccount.getPrivilege())) {
                dto.setMinimumBalanceWarning(true);
                logger.warn("Post-withdrawal balance will breach minimum — Account: {}, Tier: {}, Resulting balance: {}",
                        targetAccount.getAccountNumber(), targetAccount.getPrivilege(),
                        (targetAccount.getBalance() - dto.getWithdrawAmount()));
            }

            // Deduct the amount and record the new balance
            updatedBalance = executeWithdrawal(targetAccount.getId(), dto.getWithdrawAmount());
            transactionLogService.logWithdraw(targetAccount.getAccountNumber(), dto.getWithdrawAmount(), updatedBalance);
            logger.info("Withdrawal SUCCESSFUL — Account: {}, Amount: {}, Updated Balance: {}",
                    targetAccount.getAccountNumber(), dto.getWithdrawAmount(), updatedBalance);

        } catch (AccountNotActiveException | AccountRecordNotFoundException | IncorrectPinNumberException
                | InsufficientFundsException e) {
            logger.error("Withdrawal FAILED — Account: {}, Amount: {} | Cause: {}",
                    dto.getAccountNumber(), dto.getWithdrawAmount(), e.getMessage());
            throw e;
        }

        return buildWithdrawResponse(dto, updatedBalance);
    }

    @Override
    public DepositResponse deposit(DepositDTO dto) throws AccountRecordNotFoundException, AccountNotActiveException {
        logger.info("Deposit initiated — Account: {}, Amount: {}", dto.getAccountNumber(), dto.getDepositAmount());

        Account targetAccount = lookupAccount(dto.getAccountNumber());
        ensureAccountActive(targetAccount);

        double updatedBalance = executeDeposit(targetAccount.getId(), dto.getDepositAmount());
        transactionLogService.logDeposit(targetAccount.getAccountNumber(), dto.getDepositAmount(), updatedBalance);
        
        DepositResponse response = new DepositResponse(dto);
        response.setNewBalance(updatedBalance);
        logger.info("Deposit SUCCESSFUL — Account: {}, Amount: {}, Updated Balance: {}", targetAccount.getAccountNumber(), dto.getDepositAmount(), updatedBalance);
        return response;
    }

    @Override
    public CloseAccountResponse closeAccount(CloseAccountDTO dto) throws AccountRecordNotFoundException, IncorrectPinNumberException, InsufficientFundsException {
        logger.info("Close Account initiated — Account: {}", dto.getAccountNumber());

        Account targetAccount = lookupAccount(dto.getAccountNumber());
        
        // Ensure account is already active, can't close an already closed account
        try {
            ensureAccountActive(targetAccount);
        } catch(AccountNotActiveException e) {
            throw new InsufficientFundsException("Account is already closed or inactive.");
        }

        validatePin(targetAccount.getPinNumber(), dto.getPinNumber());

        if (targetAccount.getBalance() != 0.0) {
            throw new InsufficientFundsException("Account balance must be exactly 0.0 to close account. Current Balance: " + targetAccount.getBalance());
        }

        targetAccount.setActive(false);
        logger.info("Account Closed SUCCESSFUL — Account: {}", targetAccount.getAccountNumber());

        return new CloseAccountResponse(dto);
    }

    @Override
    public ViewTransactionsResponse viewTransactions(ViewTransactionsDTO dto) throws AccountRecordNotFoundException, IncorrectPinNumberException {
        logger.info("View Transactions initiated — Account: {}", dto.getAccountNumber());

        Account targetAccount = lookupAccount(dto.getAccountNumber());
        validatePin(targetAccount.getPinNumber(), dto.getPinNumber());

        var transactions = transactionLogService.getAllTransactions(dto.getAccountNumber());
        
        ViewTransactionsResponse response = new ViewTransactionsResponse(dto);
        response.setTransactions(transactions);
        logger.info("View Transactions SUCCESSFUL — Account: {}, Count: {}", targetAccount.getAccountNumber(), transactions.size());
        
        return response;
    }

    //
    // PRIVATE HELPER METHODS
    //

    /**
     * Checks whether the transfer amount is within the sender's daily privilege limit.
     * Throws DailyTransferLimitExceededException if the cap would be breached.
     */
    private boolean enforceDailyLimit(Account sender, double transferAmount, LocalDate date)
            throws DailyTransferLimitExceededException {
        double alreadyTransferredToday = transactionLogService.getDailyTransferTotal(sender.getAccountNumber(), date);
        double dailyMaxLimit = 0;
        if (sender.getPrivilege() == Privilege.PLATINUM) {
            dailyMaxLimit = 100000;
        } else if (sender.getPrivilege() == Privilege.GOLD) {
            dailyMaxLimit = 50000;
        } else if (sender.getPrivilege() == Privilege.SILVER) {
            dailyMaxLimit = 25000;
        }

        if (alreadyTransferredToday + transferAmount > dailyMaxLimit) {
            throw new DailyTransferLimitExceededException(
                    "Daily transfer cap reached for " + sender.getPrivilege()
                    + " tier. Cap: " + dailyMaxLimit
                    + ", Already used: " + alreadyTransferredToday
                    + ", Requested: " + transferAmount);
        }
        return true;
    }

    /** Retrieves an account by account number from the repository. */
    private Account lookupAccount(String accountNumber) throws AccountRecordNotFoundException {
        return accountRepository.getAccountByAccountNumber(accountNumber);
    }

    /** Builds a WithdrawResponse using the updated balance from the DTO. */
    private WithdrawResponse buildWithdrawResponse(WithdrawDTO dto, double updatedBalance) {
        dto.setNewBalance(updatedBalance);
        return new WithdrawResponse(dto);
    }

    /**
     * Returns true if withdrawing the given amount would take the balance
     * below the minimum required for the account's privilege tier.
     */
    private boolean willBreachMinimumBalance(double balance, double withdrawAmount, Privilege privilege) {
        return (balance - withdrawAmount) < AccountPrivilegeManager.getMinimumBalance(privilege);
    }

    /** Throws AccountNotActiveException if the account is not in an active state. */
    private boolean ensureAccountActive(Account account) throws AccountNotActiveException {
        if (!account.isActive()) {
            throw new AccountNotActiveException("Account is currently inactive and cannot be used");
        }
        return true;
    }

    /** Validates that the entered PIN matches the account's stored PIN. */
    private boolean validatePin(String storedPin, String enteredPin) throws IncorrectPinNumberException {
        if (!storedPin.equals(enteredPin)) {
            throw new IncorrectPinNumberException("The PIN you entered does not match our records");
        }
        return true;
    }

    /** Throws InsufficientFundsException if the balance cannot cover the requested amount. */
    private boolean ensureSufficientBalance(double balance, double requestedAmount) throws InsufficientFundsException {
        if (balance - requestedAmount < 0) {
            throw new InsufficientFundsException("Account balance is too low to complete this transaction");
        }
        return true;
    }

    /** Delegates the debit operation to the transaction repository. */
    private double executeWithdrawal(int id, double amount) throws AccountRecordNotFoundException {
        return transactionRepository.withdrawAmount(id, amount);
    }

    private double executeDeposit(int id, double amount) throws AccountRecordNotFoundException {
        return transactionRepository.depositAmount(id, amount);
    }

    /** Delegates the fund transfer operation to the transaction repository. */
    private double executeFundTransfer(int fromId, int toId, double amount)
            throws AccountRecordNotFoundException {
        return transactionRepository.transferAmount(fromId, toId, amount);
    }

    /** Converts a TransferModeDTO to its corresponding domain enum TransferMode. */
    private TransferMode toTransferMode(TransferModeDTO dtoMode) {
        return TransferMode.valueOf(dtoMode.name());
    }

}
