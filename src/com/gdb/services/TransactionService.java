package com.gdb.services;

import java.time.LocalDate;

import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.TransferModeDTO;
import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.dtos.responses.WithdrawResponse;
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
        // 3. Logic Rules:
        // From account and To account need to exist and are both active.
        // PIN number needs to match the PIN for from account number from DB.
        // From account needs to have sufficient balance
        // Transfer amount(s) must not exceed the maximum for the privilege level set
        // for a single day.

        try {
            logger.info("Transfer initiated - From: {}, To: {}, Amount: {}, Mode: {}",
                    dto.getFromAccountNumber(), dto.getToAccountNumber(),
                    dto.getTransferAmount(), dto.getTransferMode());

            // Fetch fromAccount and check if active
            logger.trace("Fetching fromAccount: {}", dto.getFromAccountNumber());
            Account fromAccount = getAccount(dto.getFromAccountNumber());
            checkAccountIsActive(fromAccount);
            logger.trace("fromAccount {} is ACTIVE", fromAccount.getAccountNumber());

            // Fetch toAccount and check if active
            logger.trace("Fetching toAccount: {}", dto.getToAccountNumber());
            Account toAccount = getAccount(dto.getToAccountNumber());
            checkAccountIsActive(toAccount);
            logger.trace("toAccount {} is ACTIVE", toAccount.getAccountNumber());

            // Check if pin matches
            logger.trace("Validating PIN for account: {}", fromAccount.getAccountNumber());
            checkPinNumber(fromAccount.getPinNumber(), dto.getPinNumber());
            logger.trace("PIN validated successfully");

            // Check if fromAccount has sufficient funds for this transaction
            logger.trace("Checking funds - Balance: {}, Requested: {}",
                    fromAccount.getBalance(), dto.getTransferAmount());
            checkSufficientFunds(fromAccount.getBalance(), dto.getTransferAmount());
            logger.trace("Sufficient funds confirmed");

            // Check if the Transfer is allowed for today
            logger.trace("Checking daily transfer limit for account: {} (Privilege: {})",
                    fromAccount.getAccountNumber(), fromAccount.getPrivilege());
            checkIsTransferAllowed(fromAccount, dto.getTransferAmount(), LocalDate.now());
            logger.trace("Daily transfer limit check passed");

            // Check if this transfer results in the fromAccount's balance dropping below
            // the minumum based on privilege
            if (checkBalanceDropsBelowMinimum(fromAccount.getBalance(), dto.getTransferAmount(),
                    fromAccount.getPrivilege())) {
                // then warn the user
                dto.setMinimumBalanceWarning(true);
                logger.warn("Balance will drop below minimum after transfer - Account: {}, Privilege: {}, Post-transfer balance: {}",
                        fromAccount.getAccountNumber(), fromAccount.getPrivilege(),
                        (fromAccount.getBalance() - dto.getTransferAmount()));
            }

            // Perform transfer
            // Perform transfer
            double newBalance = performTransferTransaction(fromAccount.getId(), toAccount.getId(),
                    dto.getTransferAmount());
            dto.setNewBalance(newBalance);
            logger.info("Transfer SUCCESSFUL - From: {}, To: {}, Amount: {}, New Balance: {}",
                    fromAccount.getAccountNumber(), toAccount.getAccountNumber(),
                    dto.getTransferAmount(), newBalance);

            // Save state
            FundTransfer fundTransfer = new FundTransfer(fromAccount, toAccount, dto.getTransferAmount(),
                    mapToTransferMode(dto.getTransferMode()));
            transactionLogService.logTransfer(fundTransfer, fromAccount.getBalance(), toAccount.getBalance());
            logger.trace("Transfer logged to TransactionLogStore");

            // return response
            return new TransferResponse(dto);

        } catch (Exception e) {
            // log
            logger.error("Transfer FAILED - From: {}, To: {}, Amount: {} | Reason: {}",
                    dto.getFromAccountNumber(), dto.getToAccountNumber(),
                    dto.getTransferAmount(), e.getMessage());
            System.out.println("Exception: " + e.getMessage());
            throw e;
        }
    }

    @Override
    public WithdrawResponse withdraw(WithdrawDTO dto) throws AccountRecordNotFoundException,
            AccountAlreadyExistsException, IncorrectPinNumberException, InsufficientFundsException,
            AccountNotActiveException {
        /*
         * 3. Business Rules:
         * - Account must exist and be active
         * - PIN number needs to match PIN in the DB
         * - Account related to the Account Number should have sufficient funds.
         * -- if no, then do not perform transaction and return the correct status code
         * <- Controller
         * -- if withdrawing causes balance to drop below minimum balance (dictated by
         * Privilege tier):
         * --- warn after performing this transaction
         * - Transaction log: accountNumber, transaction,
         */

        double newBalance;
        try {
            logger.info("Withdraw initiated - Account: {}, Amount: {}",
                    dto.getAccountNumber(), dto.getWithdrawAmount());

            // Retrieve the Account object
            logger.trace("Fetching account: {}", dto.getAccountNumber());
            Account account = getAccount(dto.getAccountNumber());
            // check account must exist and be active
            checkAccountIsActive(account);
            logger.trace("Account {} is ACTIVE", account.getAccountNumber());
            // check pin number
            logger.trace("Validating PIN for account: {}", account.getAccountNumber());
            checkPinNumber(account.getPinNumber(), dto.getPinNumber());
            logger.trace("PIN validated successfully");
            // check if sufficient funds
            logger.trace("Checking funds - Balance: {}, Withdrawal: {}", account.getBalance(), dto.getWithdrawAmount());
            checkSufficientFunds(account.getBalance(), dto.getWithdrawAmount());
            logger.trace("Sufficient funds confirmed");
            if (checkBalanceDropsBelowMinimum(account.getBalance(), dto.getWithdrawAmount(), account.getPrivilege())) {
                dto.setMinimumBalanceWarning(true);
                logger.warn("Balance will drop below minimum after withdrawal - Account: {}, Privilege: {}, Post-withdrawal balance: {}",
                        account.getAccountNumber(), account.getPrivilege(),
                        (account.getBalance() - dto.getWithdrawAmount()));
            }
            // perform withdraw transaction
            newBalance = performWithdrawTransaction(account.getId(), dto.getWithdrawAmount());
            transactionLogService.logWithdraw(account.getAccountNumber(), dto.getWithdrawAmount(), newBalance);
            logger.info("Withdrawal SUCCESSFUL - Account: {}, Amount: {}, New Balance: {}",
                    account.getAccountNumber(), dto.getWithdrawAmount(), newBalance);

        } catch (AccountNotActiveException | AccountRecordNotFoundException | IncorrectPinNumberException
                | InsufficientFundsException e) {
            // log — System.err.println removed; logger.error above already covers this
            logger.error("Withdrawal FAILED - Account: {}, Amount: {} | Reason: {}",
                    dto.getAccountNumber(), dto.getWithdrawAmount(), e.getMessage());
            throw e;
        }

        // return response
        return constructResponse(dto, newBalance);
    }

    //
    // PRIVATE METHODS
    //
    private boolean checkIsTransferAllowed(Account a, double transferAmount, LocalDate date)
            throws DailyTransferLimitExceededException {
        double currentTotal = transactionLogService.getDailyTransferTotal(a.getAccountNumber(), date);
        double limit = 0;
        if (a.getPrivilege() == Privilege.PLATINUM) {
            limit = 100000;
        } else if (a.getPrivilege() == Privilege.GOLD) {
            limit = 50000;
        } else if (a.getPrivilege() == Privilege.SILVER) {
            limit = 25000;
        }

        if (currentTotal + transferAmount > limit) {
            throw new DailyTransferLimitExceededException("Daily transfer limit exceeded for " + a.getPrivilege()
                    + " tier. Limit: " + limit + ", Current Total: " + currentTotal + ", Requested: " + transferAmount);
        }
        return true;
    }

    private Account getAccount(String accountNumber) throws AccountRecordNotFoundException {
        return accountRepository.getAccountByAccountNumber(accountNumber);
    }

    private WithdrawResponse constructResponse(WithdrawDTO dto, double newBalance) {
        dto.setNewBalance(newBalance);
        return new WithdrawResponse(dto);
    }

    private boolean checkBalanceDropsBelowMinimum(double balance, double withdrawAmount, Privilege privilege) {
        if (balance - withdrawAmount < AccountPrivilegeManager.getMinimumBalance(privilege)) {
            return true;
        }
        return false;
    }

    private boolean checkAccountIsActive(Account account) throws AccountNotActiveException {
        if (account.isActive()) {
            return true;
        } else {
            throw new AccountNotActiveException("This account is not Active");
        }
    }

    private boolean checkPinNumber(String validPinNumber, String dtoPinNumber) throws IncorrectPinNumberException {
        // SonarQube S1449: use equals() for PIN — case-sensitive security check
        if (validPinNumber.equals(dtoPinNumber)) {
            return true;
        } else {
            throw new IncorrectPinNumberException("Entered pin number is incorrect");
        }

    }

    private boolean checkSufficientFunds(double balance, double withdrawAmount) throws InsufficientFundsException {
        if (balance - withdrawAmount >= 0) {
            return true;
        } else {
            throw new InsufficientFundsException("Insufficient funds to perform this transaction");
        }

    }

    private double performWithdrawTransaction(int id, double requestedAmount) throws AccountRecordNotFoundException {
        return transactionRepository.withdrawAmount(id, requestedAmount);
    }

    private double performTransferTransaction(int fromId, int toId, double transferAmount)
            throws AccountRecordNotFoundException {
        return transactionRepository.transferAmount(fromId, toId, transferAmount);
    }

    private TransferMode mapToTransferMode(TransferModeDTO dtoMode) {
        return TransferMode.valueOf(dtoMode.name());
    }

}
