package com.gdb.repositories;

import com.gdb.exceptions.AccountRecordNotFoundException;

/**
 * ITransactionRepository
 */
public interface ITransactionRepository {

    public double withdrawAmount(int id, double withdrawAmount) throws AccountRecordNotFoundException;
}
