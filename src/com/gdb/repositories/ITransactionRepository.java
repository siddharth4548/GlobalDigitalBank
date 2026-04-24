package com.gdb.repositories;

import com.gdb.exceptions.AccountRecordNotFoundException;

/**
 * ITransactionRepository
 */
public interface ITransactionRepository {

    public double withdrawAmount(int id, double withdrawAmount) throws AccountRecordNotFoundException;

    public double transferAmount(int fromId, int toId, double transferAmount) throws AccountRecordNotFoundException;

    public double depositAmount(int id, double depositAmount) throws AccountRecordNotFoundException;
}
