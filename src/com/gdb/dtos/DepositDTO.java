package com.gdb.dtos;

public class DepositDTO {
    private String accountNumber;
    private double depositAmount;

    public DepositDTO(String accountNumber, double depositAmount) {
        this.accountNumber = accountNumber;
        this.depositAmount = depositAmount;
    }

    public DepositDTO() {
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public double getDepositAmount() {
        return depositAmount;
    }

    public void setDepositAmount(double depositAmount) {
        this.depositAmount = depositAmount;
    }
}
