package com.gdb.controllers;

import com.gdb.services.IAccountService;
import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.utils.AccountValidator;

/**
 * AccountController
 * Boundary Class
 */
public class AccountController implements IAccountController {

    private IAccountService accountService;
    private AccountValidator validator;

    public AccountController(IAccountService accountService, AccountValidator validator) {
        this.accountService = accountService;
        this.validator = validator;
    }

    @Override
    public OpenAccountResponse openAccount(OpenAccountDTO openAccountDto) {
        /*
         * 1. Validate Account information.
         * 
         * 2. If there is an error, we send the message back along with the status.
         * 3. Send account to account service.
         */

        if (!validateAccountInformation(openAccountDto)) {
            System.out.println("Validation failed in Controller.");
            return null;
        }

        OpenAccountResponse response = null;
        try {
            response = accountService.openAccount(openAccountDto);
            response.setHttpStatusCode(200);
            response.setMessage("Success");
        } catch (Exception e) {
            // TODO: Actually handle all the custom exceptions
            response.setHttpStatusCode(500);
            response.setMessage("Internal Server Error");
        }

        if (response == null) {
            return null;
        }

        // Receive the response and send back to the user
        return response; // eventually this should also be an HTTP response
    }

    protected boolean validateAccountInformation(OpenAccountDTO openAccountDto) {
        // Check with an if-else to find the nature of the Account information ( Savings
        // or Current)
        // Account validation performed here
        boolean isValid = true;

        // Base validations
        isValid = isValid && validator.validateName(openAccountDto.getName());
        isValid = isValid && validator.validatePin(openAccountDto.getPinNumber());
        isValid = isValid && validator.validateInitialAmount(openAccountDto.getInitialAmount());
        isValid = isValid && validator.validateMinimumBalance(openAccountDto.getPrivilegeDTO(),
                openAccountDto.getInitialAmount());

        if (openAccountDto instanceof OpenSavingsAccountDTO) {
            var savings = (OpenSavingsAccountDTO) openAccountDto;
            isValid = isValid && validator.validatePhoneNumber(savings.getPhoneNumber());
            isValid = isValid && validator.validateAadharNumber(savings.getAadharNumber());
        } else if (openAccountDto instanceof OpenCurrentAccountDTO) {
            var current = (OpenCurrentAccountDTO) openAccountDto;
            isValid = isValid && validator.validateCompanyName(current.getCompanyName());
            isValid = isValid && validator.validateCompanyRegistrationNumber(current.getRegistrationNumber());
            isValid = isValid && validator.validateWebsiteURL(current.getWebsiteURL());
        }

        return isValid;
    }
}
