package com.gdb.controllers;

import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.DepositDTO;
import com.gdb.dtos.CloseAccountDTO;
import com.gdb.dtos.ViewTransactionsDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.dtos.responses.DepositResponse;
import com.gdb.dtos.responses.CloseAccountResponse;
import com.gdb.dtos.responses.ViewTransactionsResponse;
import com.gdb.exceptions.*;
import com.gdb.services.ITransactionService;
import com.gdb.utils.TransactionValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * TransactionController
 * Boundary / Controller class that receives withdrawal and fund transfer requests
 * from the UI, validates inputs, delegates to TransactionService, and returns
 * a structured response with an appropriate HTTP status code.
 */
public class TransactionController implements ITransactionController {

    private static final Logger logger = LogManager.getLogger(TransactionController.class);

    private ITransactionService transactionService;
    private TransactionValidator validator;

    public TransactionController(ITransactionService transactionService, TransactionValidator validator) {
        this.transactionService = transactionService;
        this.validator = validator;
    }

    @Override
    public TransferResponse transfer(TransferDTO transferDTO) {
        logger.info("transfer() invoked — Sender: {}, Receiver: {}, Amount: {}",
                transferDTO.getFromAccountNumber(), transferDTO.getToAccountNumber(),
                transferDTO.getTransferAmount());

        // Validate the incoming transfer request fields
        try {
            verifyTransferInput(transferDTO);
            logger.trace("Transfer input validation cleared");
        } catch (InvalidInputException e) {
            System.err.println("Transfer input error: " + e.getMessage());
            logger.warn("Transfer blocked at validation — Reason: {}", e.getMessage());
            TransferResponse errorResponse = new TransferResponse(transferDTO);
            errorResponse.setHttpStatusCode(400);
            errorResponse.setMessage("Validation Failed: " + e.getMessage());
            return errorResponse;
        }

        // Delegate to service and handle outcomes
        TransferResponse transferResponse = null;
        try {
            transferResponse = transactionService.transfer(transferDTO);
            transferResponse.setHttpStatusCode(200);
            transferResponse.setMessage("Fund Transfer Completed");
            logger.info("Transfer processed successfully | HTTP 200");
        } catch (AccountRecordNotFoundException | AccountNotActiveException | IncorrectPinNumberException
                | InsufficientFundsException | DailyTransferLimitExceededException e) {
            transferResponse = new TransferResponse(transferDTO);
            transferResponse.setHttpStatusCode(400);
            transferResponse.setMessage("Transfer Failed: " + e.getMessage());
            logger.warn("Transfer rejected | HTTP 400 | Reason: {}", e.getMessage());
        } catch (Exception e) {
            transferResponse = new TransferResponse(transferDTO);
            transferResponse.setHttpStatusCode(500);
            transferResponse.setMessage("Unexpected Server Error: " + e.getMessage());
            logger.error("Unexpected error during transfer | HTTP 500 | Error: {}", e.getMessage(), e);
        }

        return transferResponse;
    }

    @Override
    public WithdrawResponse withdraw(WithdrawDTO withdrawDTO) {
        logger.info("withdraw() invoked — Account: {}, Amount: {}",
                withdrawDTO.getAccountNumber(), withdrawDTO.getWithdrawAmount());

        // Validate the incoming withdrawal request fields
        try {
            verifyWithdrawInput(withdrawDTO);
            logger.trace("Withdrawal input validation cleared");
        } catch (InvalidInputException e) {
            System.err.println("Withdrawal input error: " + e.getMessage());
            logger.warn("Withdrawal blocked at validation — Reason: {}", e.getMessage());
            WithdrawResponse errorResponse = new WithdrawResponse(withdrawDTO);
            errorResponse.setHttpStatusCode(400);
            errorResponse.setMessage("Validation Failed: " + e.getMessage());
            return errorResponse;
        }

        // Delegate to service and handle outcomes
        WithdrawResponse withdrawResponse = null;
        try {
            withdrawResponse = transactionService.withdraw(withdrawDTO);
            withdrawResponse.setHttpStatusCode(200);
            withdrawResponse.setMessage("Withdrawal Successful");
            logger.info("Withdrawal processed successfully | HTTP 200");
        } catch (AccountRecordNotFoundException | AccountAlreadyExistsException | IncorrectPinNumberException
                | InsufficientFundsException | AccountNotActiveException e) {
            withdrawResponse = new WithdrawResponse(withdrawDTO);
            withdrawResponse.setHttpStatusCode(400);
            withdrawResponse.setMessage("Withdrawal Failed: " + e.getMessage());
            logger.warn("Withdrawal rejected | HTTP 400 | Reason: {}", e.getMessage());
        } catch (Exception e) {
            withdrawResponse = new WithdrawResponse(withdrawDTO);
            withdrawResponse.setHttpStatusCode(500);
            withdrawResponse.setMessage("Unexpected Server Error: " + e.getMessage());
            logger.error("Unexpected error during withdrawal | HTTP 500 | Error: {}", e.getMessage(), e);
        }
        return withdrawResponse;
    }

    /**
     * Validates all fields in a WithdrawDTO before processing.
     * Throws InvalidInputException if any field is missing or invalid.
     */
    private void verifyWithdrawInput(WithdrawDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("Withdrawal request data must not be null");
        }
        validator.validateAccountNumber(dto.getAccountNumber());
        validator.validatePin(dto.getPinNumber());
        validator.validateWithdrawAmount(dto.getWithdrawAmount());
    }

    /**
     * Validates all fields in a TransferDTO before processing.
     * Throws InvalidInputException if any field is missing or invalid.
     */
    private void verifyTransferInput(TransferDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("Transfer request data must not be null");
        }
        validator.validateAccountNumber(dto.getFromAccountNumber());
        validator.validateAccountNumber(dto.getToAccountNumber());
        validator.validateTransferAmount(dto.getTransferAmount());
        validator.validatePin(dto.getPinNumber());
    }

    @Override
    public DepositResponse deposit(DepositDTO dto) {
        logger.info("deposit() invoked — Account: {}, Amount: {}", dto.getAccountNumber(), dto.getDepositAmount());

        try {
            verifyDepositInput(dto);
        } catch (InvalidInputException e) {
            DepositResponse errorResponse = new DepositResponse(dto);
            errorResponse.setHttpStatusCode(400);
            errorResponse.setMessage("Validation Failed: " + e.getMessage());
            return errorResponse;
        }

        DepositResponse response = null;
        try {
            response = transactionService.deposit(dto);
            response.setHttpStatusCode(200);
            response.setMessage("Deposit Successful");
        } catch (AccountRecordNotFoundException | AccountNotActiveException e) {
            response = new DepositResponse(dto);
            response.setHttpStatusCode(400);
            response.setMessage("Deposit Failed: " + e.getMessage());
        } catch (Exception e) {
            response = new DepositResponse(dto);
            response.setHttpStatusCode(500);
            response.setMessage("Unexpected Server Error: " + e.getMessage());
        }
        return response;
    }

    @Override
    public CloseAccountResponse closeAccount(CloseAccountDTO dto) {
        logger.info("closeAccount() invoked — Account: {}", dto.getAccountNumber());

        try {
            verifyCloseAccountInput(dto);
        } catch (InvalidInputException e) {
            CloseAccountResponse errorResponse = new CloseAccountResponse(dto);
            errorResponse.setHttpStatusCode(400);
            errorResponse.setMessage("Validation Failed: " + e.getMessage());
            return errorResponse;
        }

        CloseAccountResponse response = null;
        try {
            response = transactionService.closeAccount(dto);
            response.setHttpStatusCode(200);
            response.setMessage("Account Successfully Closed");
        } catch (AccountRecordNotFoundException | IncorrectPinNumberException | InsufficientFundsException e) {
            response = new CloseAccountResponse(dto);
            response.setHttpStatusCode(400);
            response.setMessage("Account Closure Failed: " + e.getMessage());
        } catch (Exception e) {
            response = new CloseAccountResponse(dto);
            response.setHttpStatusCode(500);
            response.setMessage("Unexpected Server Error: " + e.getMessage());
        }
        return response;
    }

    @Override
    public ViewTransactionsResponse viewTransactions(ViewTransactionsDTO dto) {
        logger.info("viewTransactions() invoked — Account: {}", dto.getAccountNumber());

        try {
            verifyViewTransactionsInput(dto);
        } catch (InvalidInputException e) {
            ViewTransactionsResponse errorResponse = new ViewTransactionsResponse(dto);
            errorResponse.setHttpStatusCode(400);
            errorResponse.setMessage("Validation Failed: " + e.getMessage());
            return errorResponse;
        }

        ViewTransactionsResponse response = null;
        try {
            response = transactionService.viewTransactions(dto);
            response.setHttpStatusCode(200);
            response.setMessage("Transactions Retrieved Successfully");
        } catch (AccountRecordNotFoundException | IncorrectPinNumberException e) {
            response = new ViewTransactionsResponse(dto);
            response.setHttpStatusCode(400);
            response.setMessage("View Transactions Failed: " + e.getMessage());
        } catch (Exception e) {
            response = new ViewTransactionsResponse(dto);
            response.setHttpStatusCode(500);
            response.setMessage("Unexpected Server Error: " + e.getMessage());
        }
        return response;
    }

    private void verifyViewTransactionsInput(ViewTransactionsDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("View Transactions request data must not be null");
        }
        validator.validateAccountNumber(dto.getAccountNumber());
        validator.validatePin(dto.getPinNumber());
    }

    private void verifyDepositInput(DepositDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("Deposit request data must not be null");
        }
        validator.validateAccountNumber(dto.getAccountNumber());
        validator.validateDepositAmount(dto.getDepositAmount());
    }

    private void verifyCloseAccountInput(CloseAccountDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("Close account request data must not be null");
        }
        validator.validateAccountNumber(dto.getAccountNumber());
        validator.validatePin(dto.getPinNumber());
    }
}
