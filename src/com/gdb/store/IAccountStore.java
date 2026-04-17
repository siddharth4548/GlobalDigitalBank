package com.gdb.store;

/**
 * IAccountStore
 */
public interface IAccountStore {

    public boolean checkIfAccountIsBlacklisted(String aadharNumber);
}
