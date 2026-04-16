package com.gdb.controllers;

import com.gdb.services.AccountService;
import com.gdb.dtos.OpenAccountDTO;

// Boundary Class
// Will interact with the user input, perform necessary validations

//Class that will interact with the user input, Perform necessary validations, and also provide response to the user.
// Boundary Class
public class AccountController {

    public void openAccount(OpenAccountDTO openAccountDto) {
        /*
         * 1. Validate Account information.
         * 
         * 2. If there is an error, we send the message back along with the status.
         * 3. Send account to account service.
         */
        System.out.println("I am in Account Controller open method.");
        AccountService accountService = new AccountService();
        accountService.openAccount(openAccountDto);
        // Receive the response and send back to the user

    }

    protected boolean validateAccountInformation(OpenAccountDTO openAccountDto) {
        // Check with an if-else to find the nature of the Account information ( Savings
        // or Current)
        // Account validation performed here
        //

        return false;
    }
}
