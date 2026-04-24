package com.gdb.dtos.responses;

import java.util.List;
import com.gdb.dtos.ViewTransactionsDTO;
import com.gdb.models.Transaction;

public class ViewTransactionsResponse {
    private ViewTransactionsDTO viewTransactionsDTO;
    private List<Transaction> transactions;
    private int httpStatusCode;
    private String message;

    public ViewTransactionsResponse(ViewTransactionsDTO viewTransactionsDTO) {
        this.viewTransactionsDTO = viewTransactionsDTO;
    }

    public ViewTransactionsDTO getViewTransactionsDTO() {
        return viewTransactionsDTO;
    }

    public void setViewTransactionsDTO(ViewTransactionsDTO viewTransactionsDTO) {
        this.viewTransactionsDTO = viewTransactionsDTO;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<Transaction> transactions) {
        this.transactions = transactions;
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
}
