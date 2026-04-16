package com.gdb.services;

import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.repositories.AccountRepository;

/**
 * AccountService
 * Control Class: Has logic
 */
public class AccountService {

    public void openAccount(OpenAccountDTO openAccountDTO) {
        if (openAccountDTO instanceof OpenSavingsAccountDTO) {
            if(validateAge())

        } else if (openAccountDTO instanceof OpenCurrentAccountDTO) {

        }
        /*
         * 1. Check if it is Savings or Current account.
         * 2. if savings account
         * 2.1 Check if age is greater than 18 (if not throw exception back)
         * 2.2 Check if account exists based on aadhar number.
         * 2.2.1 Check if account exists and active or not.
         * 2.3 Check if aadhar number is blacklisted.
         * 2.4 Check if the aadhar number is valid by contacting the API.
         * 2.5 Generate a new account number
         * 2.6 Activate the account and Set the activated date to current date
         * 2.7 Store Account data in the database as an activated account.
         * 2.8 Log the transaction into a file.
         * 2.9 Return the account information with account number generated to the user
         * 
         * 3.1 Check if account exists based on Company registration number.
         * 3.1.1 Check if account exists and active or not.
         * 3.2 Check if company registration number is blacklisted.
         * 3.3 Check if the company registration number is valid by contacting the API.
         * 3.4 Generate a new account number.
         * 3.5 Activate the account and Set the activated date to current date
         * 3.6 Store Account data in the database as an activated account.
         * 3.7 Log the transaction into a file.
         * 3.8 Return the account information with account number generated to the user
         */
        System.out.println("I am in AccountService open method.");
        AccountRepository accountRepository = new AccountRepository();
        accountRepository.openAccount();
    }

}
