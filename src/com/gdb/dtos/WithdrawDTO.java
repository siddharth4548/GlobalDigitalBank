package com.gdb.dtos;

/**
 * WithdrawDTO
 */
public class WithdrawDTO {
    private String accountNumber;
    private double withdrawAmount;
    private String pinNumber;
    private boolean shouldWarnUser;
    private double newBalance;

    public WithdrawDTO(String accountNumber, double withdrawAmount, String pinNumber) {
        this.accountNumber = accountNumber;
        this.withdrawAmount = withdrawAmount;
        this.pinNumber = pinNumber;
        newBalance = 0;
        shouldWarnUser = false;
    }

    public void setNewBalance(double newBalance) {
        this.newBalance = newBalance;
    }

    public double getNewBalance() {
        return newBalance;
    }

    public void setShouldWarnUser(boolean shouldWarnUser) {
        this.shouldWarnUser = shouldWarnUser;
    }

    public boolean getShouldWarnUser() {
        return shouldWarnUser;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public double getWithdrawAmount() {
        return withdrawAmount;
    }

    public void setWithdrawAmount(double withdrawAmount) {
        this.withdrawAmount = withdrawAmount;
    }

    public String getPinNumber() {
        return pinNumber;
    }

    public void setPinNumber(String pinNumber) {
        this.pinNumber = pinNumber;
    }

}
