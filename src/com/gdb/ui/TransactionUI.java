package com.gdb.ui;

import java.util.Scanner;

public class TransactionUI {

    public void withdraw() {
        /*
         * Requirements
         * 1. User enters the following details:
         * - Account Number
         * - PIN number
         * - Amount to be withdrawn
         *
         * 2. Validation Rules :
         * - Account number: cannot be null, cannot have alphabets
         * - Pin number: cannot be null, cannot have alphabets, 4 digits
         *
         * 3. Business Rules:
         * - Account must exist and be active
         * - PIN number needs to match PIN in the DB
         * - Account related to the Account Number should have sufficient funds.
         * -- if no, then do not perform transaction and return the correct status code
         * -- if withdrawing causes balance to drop below minimum balance (dictated by
         * Privilege tier):
         * --- warn after performing this transaction
         * - Transaction log: accountNumber, transaction,
         */

    }

    private void acceptWithdrawDetails(Scanner sc) {
        // acceptAccountNumber(sc)
    }

    private void validateWithdrawInputDetails(Scanner sc) {

    }

}
