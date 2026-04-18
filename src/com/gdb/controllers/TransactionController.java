package com.gdb.controllers;

import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.exceptions.*;
import com.gdb.services.ITransactionService;
import com.gdb.utils.TransactionValidator;

/**
 * TransactionController
 */
public class TransactionController implements ITransactionController {

    private ITransactionService transactionService;
    private TransactionValidator validator;

    public TransactionController(ITransactionService transactionService, TransactionValidator validator) {
        this.transactionService = transactionService;
        this.validator = validator;
    }

    @Override
    public TransferResponse transfer(TransferDTO transferDTO) {
        try {
            validateTransferRequest(transferDTO);
        } catch (InvalidInputException e) {
            System.err.println("Validation failed: " + e.getMessage());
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
        } catch (AccountRecordNotFoundException | AccountNotActiveException | IncorrectPinNumberException
                | InsufficientFundsException | DailyTransferLimitExceededException e) {
            response = new TransferResponse(transferDTO);
            response.setHttpStatusCode(400);
            response.setMessage("Error: " + e.getMessage());
        } catch (Exception e) {
            response = new TransferResponse(transferDTO);
            response.setHttpStatusCode(500);
            response.setMessage("Internal Server Error: " + e.getMessage());
        }

        return response;
    }

    @Override
    public WithdrawResponse withdraw(WithdrawDTO withdrawDTO) {
        try {
            validateWithdrawRequest(withdrawDTO);
        } catch (InvalidInputException e) {
            System.err.println("Validation failed: " + e.getMessage());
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
        } catch (AccountRecordNotFoundException | AccountAlreadyExistsException | IncorrectPinNumberException
                | InsufficientFundsException | AccountNotActiveException e) {
            response = new WithdrawResponse(withdrawDTO);
            response.setHttpStatusCode(400);
            response.setMessage("Error: " + e.getMessage());
        } catch (Exception e) {
            response = new WithdrawResponse(withdrawDTO);
            response.setHttpStatusCode(500);
            response.setMessage("Internal Server Error: " + e.getMessage());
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
