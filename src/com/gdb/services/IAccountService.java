package com.gdb.services;

import java.util.List;

import com.gdb.dtos.OpenAccountDTO;
import com.gdb.models.Account;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.BlacklistedAadharOrCompanyException;
import com.gdb.exceptions.InvalidAadharException;
import com.gdb.exceptions.InvalidAgeException;
import com.gdb.dtos.responses.OpenAccountResponse;

/**
 * IAccountService
 */
public interface IAccountService {
    public OpenAccountResponse openAccount(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException;

    public List<Account> getAllAccounts();
}
