package com.gdb.controllers;

import com.gdb.dtos.responses.WithdrawResponse;

/**
 * ITransactionController
 */
public interface ITransactionController {

    public WithdrawResponse withdraw();
}
