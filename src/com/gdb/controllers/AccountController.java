package com.gdb.controllers;

import java.util.List;

import com.gdb.services.IAccountService;
import com.gdb.dtos.OpenAccountDTO;
import com.gdb.models.Account;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.*;
import com.gdb.utils.AccountValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * AccountController
 * Boundary / Controller class responsible for receiving account-opening requests
 * from the UI layer, running input validations, delegating to the service layer,
 * and returning structured responses with appropriate HTTP status codes.
 */
public class
AccountController implements IAccountController {

    private static final Logger logger = LogManager.getLogger(AccountController.class);

    private IAccountService accountService;
    private AccountValidator validator;

    public AccountController(IAccountService accountService, AccountValidator validator) {
        this.accountService = accountService;
        this.validator = validator;
    }

    @Override
    public OpenAccountResponse openAccount(OpenAccountDTO openAccountDto) {
        logger.info("openAccount() invoked — Applicant: {}, Type: {}",
                openAccountDto.getName(), openAccountDto.getClass().getSimpleName());

        // Step 1: Run field-level validation before engaging the service layer
        try {
            validateAccountInformation(openAccountDto);
            logger.trace("Input validation passed for applicant: {}", openAccountDto.getName());
        } catch (InvalidInputException e) {
            System.err.println("Input validation error in controller: " + e.getMessage());
            logger.warn("Account opening rejected at validation stage — Applicant: {}, Reason: {}",
                    openAccountDto.getName(), e.getMessage());
            OpenAccountResponse errorResponse = new OpenAccountResponse(openAccountDto);
            errorResponse.setHttpStatusCode(400);
            errorResponse.setMessage("Validation Failed: " + e.getMessage());
            return errorResponse;
        }

        // Step 2: Pass validated request to the service layer
        OpenAccountResponse controllerResponse = null;
        try {
            controllerResponse = accountService.openAccount(openAccountDto);
            controllerResponse.setHttpStatusCode(200);
            controllerResponse.setMessage("Account Registration Successful");
            logger.info("Account opened for: {} | HTTP 200", openAccountDto.getName());
        } catch (InvalidAgeException | AccountAlreadyExistsException | BlacklistedAadharOrCompanyException
                | InvalidAadharException e) {
            controllerResponse = new OpenAccountResponse(openAccountDto);
            controllerResponse.setHttpStatusCode(400);
            controllerResponse.setMessage("Request Rejected: " + e.getMessage());
            logger.warn("Account opening failed — Applicant: {} | HTTP 400 | Reason: {}",
                    openAccountDto.getName(), e.getMessage());
        } catch (Exception e) {
            controllerResponse = new OpenAccountResponse(openAccountDto);
            controllerResponse.setHttpStatusCode(500);
            controllerResponse.setMessage("Unexpected Server Error: " + e.getMessage());
            logger.error("Unhandled exception during account opening — Applicant: {} | HTTP 500 | Error: {}",
                    openAccountDto.getName(), e.getMessage(), e);
        }

        return controllerResponse;
    }

    /**
     * Validates all input fields on the OpenAccountDTO.
     * Throws InvalidInputException if any field fails its validation rule.
     */
    protected void validateAccountInformation(OpenAccountDTO openAccountDto) throws InvalidInputException {
        if (openAccountDto == null) {
            throw new InvalidInputException("Account application data must not be null");
        }

        // Common validations applied to all account types
        validator.validateName(openAccountDto.getName());
        validator.validatePin(openAccountDto.getPinNumber());
        validator.validateInitialAmount(openAccountDto.getInitialAmount());
        validator.validateMinimumBalance(openAccountDto.getPrivilegeDTO(),
                openAccountDto.getInitialAmount());

        // Type-specific validations
        if (openAccountDto instanceof OpenSavingsAccountDTO) {
            var savingsDetails = (OpenSavingsAccountDTO) openAccountDto;
            validator.validatePhoneNumber(savingsDetails.getPhoneNumber());
            validator.validateAadharNumber(savingsDetails.getAadharNumber());
        } else if (openAccountDto instanceof OpenCurrentAccountDTO) {
            var currentDetails = (OpenCurrentAccountDTO) openAccountDto;
            validator.validateCompanyName(currentDetails.getCompanyName());
            validator.validateCompanyRegistrationNumber(currentDetails.getRegistrationNumber());
            validator.validateWebsiteURL(currentDetails.getWebsiteURL());
        }
    }

    @Override
    public List<Account> getAllAccounts() {
        return accountService.getAllAccounts();
    }
}
