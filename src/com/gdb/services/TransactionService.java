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

/**
 * TransactionService
 */
public class TransactionService implements ITransactionService {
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
            // Fetch fromAccount and check if active
            Account fromAccount = getAccount(dto.getFromAccountNumber());
            checkAccountIsActive(fromAccount);

            // Fetch toAccount and check if active
            Account toAccount = getAccount(dto.getToAccountNumber());
            checkAccountIsActive(toAccount);

            // Check if pin matches
            checkPinNumber(fromAccount.getPinNumber(), dto.getPinNumber());

            // Check if fromAccount has sufficient funds for this transaction
            checkSufficientFunds(fromAccount.getBalance(), dto.getTransferAmount());

            // Check if the Transfer is allowed for today
            checkIsTransferAllowed(fromAccount, dto.getTransferAmount(), LocalDate.now());

            // Check if this transfer results in the fromAccount's balance dropping below
            // the minumum based on privilege
            if (checkBalanceDropsBelowMinimum(fromAccount.getBalance(), dto.getTransferAmount(),
                    fromAccount.getPrivilege())) {
                // then warn the user
                dto.setMinimumBalanceWarning(true);
            }

            // Perform transfer
            // Perform transfer
            double newBalance = performTransferTransaction(fromAccount.getId(), toAccount.getId(),
                    dto.getTransferAmount());
            dto.setNewBalance(newBalance);

            // Save state
            FundTransfer fundTransfer = new FundTransfer(fromAccount, toAccount, dto.getTransferAmount(),
                    mapToTransferMode(dto.getTransferMode()));
            transactionLogService.logTransfer(fundTransfer, fromAccount.getBalance(), toAccount.getBalance());

            // return response
            return new TransferResponse(dto);

        } catch (Exception e) {
            // log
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
            // Retrieve the Account object
            Account account = getAccount(dto.getAccountNumber());
            // check account must exist and be active
            checkAccountIsActive(account);
            // check pin number
            checkPinNumber(account.getPinNumber(), dto.getPinNumber());
            // check if sufficient funds
            checkSufficientFunds(account.getBalance(), dto.getWithdrawAmount());
            if (checkBalanceDropsBelowMinimum(account.getBalance(), dto.getWithdrawAmount(), account.getPrivilege())) {
                dto.setMinimumBalanceWarning(true);
            }
            // perform withdraw transaction
            newBalance = performWithdrawTransaction(account.getId(), dto.getWithdrawAmount());
            transactionLogService.logWithdraw(account.getAccountNumber(), dto.getWithdrawAmount(), newBalance);

        } catch (AccountNotActiveException | AccountRecordNotFoundException | IncorrectPinNumberException
                | InsufficientFundsException e) {
            // log
            System.err.println("Exception: " + e.getMessage());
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
        if (validPinNumber.equalsIgnoreCase(dtoPinNumber)) {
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
