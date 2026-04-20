package com.gdb.controllers;

import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.exceptions.*;
import com.gdb.services.ITransactionService;
import com.gdb.utils.TransactionValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * TransactionController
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
        logger.info("transfer() called - From: {}, To: {}, Amount: {}",
                transferDTO.getFromAccountNumber(), transferDTO.getToAccountNumber(), transferDTO.getTransferAmount());
        try {
            validateTransferRequest(transferDTO);
            logger.trace("Transfer request validation passed");
        } catch (InvalidInputException e) {
            System.err.println("Validation failed: " + e.getMessage());
            logger.warn("Transfer validation failed | Reason: {}", e.getMessage());
            TransferResponse response = new TransferResponse(transferDTO);
            response.setHttpStatusCode(400);
            response.setMessage("Validation Error: " + e.getMessage());
            return response;

        }

        TransferResponse response = null;
        try {
            response = transactionService.transfer(transferDTO);
            response.setHttpStatusCode(200);
            response.setMessage("Transfer Successful");
            logger.info("Transfer completed successfully | Status: 200");
        } catch (AccountRecordNotFoundException | AccountNotActiveException | IncorrectPinNumberException
                | InsufficientFundsException | DailyTransferLimitExceededException e) {
            response = new TransferResponse(transferDTO);
            response.setHttpStatusCode(400);
            response.setMessage("Error: " + e.getMessage());
            logger.warn("Transfer rejected | Status: 400 | Reason: {}", e.getMessage());
        } catch (Exception e) {
            response = new TransferResponse(transferDTO);
            response.setHttpStatusCode(500);
            response.setMessage("Internal Server Error: " + e.getMessage());
            logger.error("Internal server error during transfer | Status: 500 | Error: {}", e.getMessage(), e);
        }

        return response;
    }

    @Override
    public WithdrawResponse withdraw(WithdrawDTO withdrawDTO) {
        logger.info("withdraw() called - Account: {}, Amount: {}",
                withdrawDTO.getAccountNumber(), withdrawDTO.getWithdrawAmount());
        try {
            validateWithdrawRequest(withdrawDTO);
            logger.trace("Withdraw request validation passed");
        } catch (InvalidInputException e) {
            System.err.println("Validation failed: " + e.getMessage());
            logger.warn("Withdraw validation failed | Reason: {}", e.getMessage());
            WithdrawResponse response = new WithdrawResponse(withdrawDTO);
            response.setHttpStatusCode(400);
            response.setMessage("Validation Error: " + e.getMessage());
            return response;
        }

        WithdrawResponse response = null;
        try {
            response = transactionService.withdraw(withdrawDTO);
            response.setHttpStatusCode(200);
            response.setMessage("Success");
            logger.info("Withdrawal completed successfully | Status: 200");
        } catch (AccountRecordNotFoundException | AccountAlreadyExistsException | IncorrectPinNumberException
                | InsufficientFundsException | AccountNotActiveException e) {
            response = new WithdrawResponse(withdrawDTO);
            response.setHttpStatusCode(400);
            response.setMessage("Error: " + e.getMessage());
            logger.warn("Withdraw rejected | Status: 400 | Reason: {}", e.getMessage());
        } catch (Exception e) {
            response = new WithdrawResponse(withdrawDTO);
            response.setHttpStatusCode(500);
            response.setMessage("Internal Server Error: " + e.getMessage());
            logger.error("Internal server error during withdrawal | Status: 500 | Error: {}", e.getMessage(), e);
        }
        return response;
    }

    private void validateWithdrawRequest(WithdrawDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("DTO cannot be null");
        }
        validator.validateAccountNumber(dto.getAccountNumber());
        validator.validatePin(dto.getPinNumber());
        validator.validateWithdrawAmount(dto.getWithdrawAmount());
    }

    private void validateTransferRequest(TransferDTO dto) throws InvalidInputException {
        if (dto == null) {
            throw new InvalidInputException("DTO cannot be null");
        }

        validator.validateAccountNumber(dto.getFromAccountNumber());
        validator.validateAccountNumber(dto.getToAccountNumber());
        validator.validateTransferAmount(dto.getTransferAmount());
        validator.validatePin(dto.getPinNumber());

    }
}
