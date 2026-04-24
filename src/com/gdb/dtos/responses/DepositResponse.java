package com.gdb.dtos.responses;

import com.gdb.dtos.DepositDTO;

public class DepositResponse {
    private DepositDTO depositDTO;
    private int httpStatusCode;
    private String message;
    private double newBalance;

    public DepositResponse(DepositDTO depositDTO) {
        this.depositDTO = depositDTO;
    }

    public DepositDTO getDepositDTO() {
        return depositDTO;
    }

    public void setDepositDTO(DepositDTO depositDTO) {
        this.depositDTO = depositDTO;
    }

    public int getHttpStatusCode() {
        return httpStatusCode;
    }

    public void setHttpStatusCode(int httpStatusCode) {
        this.httpStatusCode = httpStatusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public double getNewBalance() {
        return newBalance;
    }

    public void setNewBalance(double newBalance) {
        this.newBalance = newBalance;
    }
}
