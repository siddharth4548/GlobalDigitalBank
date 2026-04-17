package com.gdb.services;

import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.responses.WithdrawResponse;

/**
 * ITransactionService
 */
public interface ITransactionService {

    // TODO: actually list the exceptions thrown
    public WithdrawResponse withdraw(WithdrawDTO dto) throws Exception;
}
