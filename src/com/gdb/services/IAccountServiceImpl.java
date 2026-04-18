package com.gdb.services;

import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.AccountAlreadyExistsException;
import com.gdb.exceptions.BlacklistedAadharOrCompanyException;
import com.gdb.exceptions.InvalidAadharException;
import com.gdb.exceptions.InvalidAgeException;

/**
 * IAccountServiceImpl
 * Strategy interface for specific account type implementations.
 */
public interface IAccountServiceImpl {
    OpenAccountResponse open(OpenAccountDTO openAccountDTO) throws InvalidAgeException,
            BlacklistedAadharOrCompanyException, AccountAlreadyExistsException, InvalidAadharException;
}
