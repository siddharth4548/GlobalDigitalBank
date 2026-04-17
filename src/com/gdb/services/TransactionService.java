package com.gdb.services;

import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.AccountNotActiveException;
import com.gdb.exceptions.AccountRecordNotFoundException;
import com.gdb.exceptions.IncorrectPinNumberException;
import com.gdb.exceptions.InsufficientFundsException;
import com.gdb.models.Account;
import com.gdb.models.Privilege;
import com.gdb.repositories.IAccountRepository;
import com.gdb.repositories.ITransactionRepository;

/**
 * TransactionService
 */
public class TransactionService implements ITransactionService {
    private IAccountRepository accountRepository;
    private ITransactionRepository transactionRepository;

    public TransactionService(IAccountRepository accountRepository, ITransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.accountRepository = accountRepository;
    }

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

        // Flow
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
                dto.setShouldWarnUser(true);
            }
            // perform withdraw transaction
            newBalance = performWithdrawTransaction(account.getId(), dto.getWithdrawAmount());

        } catch (AccountNotActiveException | AccountRecordNotFoundException | IncorrectPinNumberException
                | InsufficientFundsException e) {
            // log
            System.err.println("Exception: " + e.getMessage());
            throw e;
        }

        // return response
        return constructResponse(dto, newBalance);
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

    private double performWithdrawTransaction(int id, double withdrawAmount) throws AccountRecordNotFoundException {
        return transactionRepository.withdrawAmount(id, withdrawAmount);
    }

}
