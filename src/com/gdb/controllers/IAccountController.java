package com.gdb.controllers;

import java.util.List;

import com.gdb.dtos.OpenAccountDTO;
import com.gdb.models.Account;
import com.gdb.dtos.responses.OpenAccountResponse;

/**
 * IAccountController
 */
public interface IAccountController {
    public OpenAccountResponse openAccount(OpenAccountDTO openAccountDto);

    public List<Account> getAllAccounts();
}
