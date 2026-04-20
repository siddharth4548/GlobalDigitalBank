package com.gdb.controllers;

import com.gdb.services.IAccountService;
import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.*;
import com.gdb.utils.AccountValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * AccountController
 * Boundary Class
 */
public class AccountController implements IAccountController {

    private static final Logger logger = LogManager.getLogger(AccountController.class);

    private IAccountService accountService;
    private AccountValidator validator;

    public AccountController(IAccountService accountService, AccountValidator validator) {
        this.accountService = accountService;
        this.validator = validator;
    }

    @Override
    public OpenAccountResponse openAccount(OpenAccountDTO openAccountDto) {
        logger.info("openAccount() called for: {} (type: {})",
                openAccountDto.getName(), openAccountDto.getClass().getSimpleName());
        try {
            validateAccountInformation(openAccountDto);
            logger.trace("Controller-level validation passed for: {}", openAccountDto.getName());
        } catch (InvalidInputException e) {
            System.err.println("Validation failed in Controller: " + e.getMessage());
            logger.warn("Open account validation failed for {} | Reason: {}", openAccountDto.getName(), e.getMessage());
            OpenAccountResponse response = new OpenAccountResponse(openAccountDto);
            response.setHttpStatusCode(400);
            response.setMessage("Validation Error: " + e.getMessage());
            return response;
        }

        OpenAccountResponse response = null;
        try {
            response = accountService.openAccount(openAccountDto);
            response.setHttpStatusCode(200);
            response.setMessage("Account Opened Successfully");
            logger.info("Account opened successfully for: {} | Status: 200", openAccountDto.getName());
        } catch (InvalidAgeException | AccountAlreadyExistsException | BlacklistedAadharOrCompanyException
                | InvalidAadharException e) {
            response = new OpenAccountResponse(openAccountDto);
            response.setHttpStatusCode(400);
            response.setMessage("Error: " + e.getMessage());
            logger.warn("Open account rejected for {} | Status: 400 | Reason: {}", openAccountDto.getName(), e.getMessage());
        } catch (Exception e) {
            response = new OpenAccountResponse(openAccountDto);
            response.setHttpStatusCode(500);
            response.setMessage("Internal Server Error: " + e.getMessage());
            logger.error("Internal server error during openAccount for {} | Status: 500 | Error: {}",
                    openAccountDto.getName(), e.getMessage(), e);
        }

        return response;
    }

    protected void validateAccountInformation(OpenAccountDTO openAccountDto) throws InvalidInputException {
        if (openAccountDto == null) {
            throw new InvalidInputException("Account details cannot be null");
        }

        // Base validations
        validator.validateName(openAccountDto.getName());
        validator.validatePin(openAccountDto.getPinNumber());
        validator.validateInitialAmount(openAccountDto.getInitialAmount());
        validator.validateMinimumBalance(openAccountDto.getPrivilegeDTO(),
                openAccountDto.getInitialAmount());

        if (openAccountDto instanceof OpenSavingsAccountDTO) {
            var savings = (OpenSavingsAccountDTO) openAccountDto;
            validator.validatePhoneNumber(savings.getPhoneNumber());
            validator.validateAadharNumber(savings.getAadharNumber());
        } else if (openAccountDto instanceof OpenCurrentAccountDTO) {
            var current = (OpenCurrentAccountDTO) openAccountDto;
            validator.validateCompanyName(current.getCompanyName());
            validator.validateCompanyRegistrationNumber(current.getRegistrationNumber());
            validator.validateWebsiteURL(current.getWebsiteURL());
        }
    }
}
