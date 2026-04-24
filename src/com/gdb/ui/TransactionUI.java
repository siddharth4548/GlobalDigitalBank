package com.gdb.ui;

import com.gdb.controllers.ITransactionController;
import com.gdb.dtos.TransferDTO;
import com.gdb.dtos.TransferModeDTO;
import com.gdb.dtos.WithdrawDTO;
import com.gdb.dtos.DepositDTO;
import com.gdb.dtos.CloseAccountDTO;
import com.gdb.dtos.ViewTransactionsDTO;
import com.gdb.dtos.responses.TransferResponse;
import com.gdb.dtos.responses.WithdrawResponse;
import com.gdb.dtos.responses.DepositResponse;
import com.gdb.dtos.responses.CloseAccountResponse;
import com.gdb.dtos.responses.ViewTransactionsResponse;
import com.gdb.exceptions.InvalidInputException;
import com.gdb.utils.TransactionValidator;
import com.gdb.models.Transaction;
import java.time.format.DateTimeFormatter;

import java.util.Scanner;
import java.util.List;

public class TransactionUI {

    private ITransactionController transactionController;

    public TransactionUI(ITransactionController transactionController) {
        this.transactionController = transactionController;
    }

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

        Scanner sc = new Scanner(System.in);
        WithdrawDTO withdrawDto = acceptWithdrawDetails(sc);

        WithdrawResponse response = transactionController.withdraw(withdrawDto);
        if (response.getHttpStatusCode() != 200) {
            System.out.println("Withdraw Transaction failed.");
            System.out.println("Details: " + response.getMessage());
            return;
        }
        displayWithdrawResponse(response);
    }

    public void transfer() {
        Scanner sc = new Scanner(System.in);
        /*
         * Requirements:
         * 1. User will be asked to provide the following details:
         * From Account number
         * To Account number
         * Amount to be transferred
         * Transfer Mode - NEFT, RTGS, IMPS
         * PIN number
         *
         * 2. Validation Rules:
         * From Account number = cannot be null, cannot have alphabets
         * To Account number = cannot be null, cannot have alphabets
         * PIN number - cannot be null, cannot have alphabets
         * From Account number and To account number cannot be the same
         * Amount to be transffered cannot be less than or equal to zero
         * Transfer mode needs to be one of these (NEFT, RTGS, IMPS)
         * 
         * 3. Logic Rules:
         * From account and To account need to exist and are both active.
         * PIN number needs to match the PIN for from account number from DB.
         * From account needs to have sufficient balance
         * Transfer amount has to be a maximum of the privilege level set for the user
         * for a single day.
         * 
         * After transfer is made, return should be
         * From Account number
         * To Account number
         * Amount to be transferred
         * Remaining balance
         * Status
         * Message
         */
        TransferDTO transferDTO = acceptTransferDetails(sc);
        TransferResponse response = transactionController.transfer(transferDTO);
        if (response.getHttpStatusCode() != 200) {
            System.out.println("Transfer transaction has failed");
            System.out.println("Details: " + response.getMessage());
        }

        displayTransferResponse(response);
    }

    public void deposit() {
        Scanner sc = new Scanner(System.in);
        DepositDTO depositDto = acceptDepositDetails(sc);

        DepositResponse response = transactionController.deposit(depositDto);
        if (response.getHttpStatusCode() != 200) {
            System.out.println("Deposit Transaction failed.");
            System.out.println("Details: " + response.getMessage());
            return;
        }
        displayDepositResponse(response);
    }

    public void viewTransactions() {
        Scanner sc = new Scanner(System.in);
        ViewTransactionsDTO dto = acceptViewTransactionsDetails(sc);

        ViewTransactionsResponse response = transactionController.viewTransactions(dto);
        if (response.getHttpStatusCode() != 200) {
            System.out.println("View Transactions failed.");
            System.out.println("Details: " + response.getMessage());
            return;
        }
        displayViewTransactionsResponse(response);
    }

    public void closeAccount() {
        Scanner sc = new Scanner(System.in);
        CloseAccountDTO closeAccountDto = acceptCloseAccountDetails(sc);

        CloseAccountResponse response = transactionController.closeAccount(closeAccountDto);
        if (response.getHttpStatusCode() != 200) {
            System.out.println("Close Account failed.");
            System.out.println("Details: " + response.getMessage());
            return;
        }
        
        System.out.println("\n Account Closed Successfully ");
        System.out.println("------------------------------------\n");
        System.out.println("Message: " + response.getMessage());
        System.out.println("------------------------------------\n");
    }

    //
    // PRIVATE methods
    //

    private TransferDTO acceptTransferDetails(Scanner sc) {
        var tv = new TransactionValidator();
        String fromAccountNumber = acceptAccountNumber(sc, tv, "Enter your account number: ");
        String toAccountNumber = acceptAccountNumber(sc, tv, "Enter destination account number: ");
        double transferAmount = acceptTransferAmount(sc, tv);
        TransferModeDTO transferMode = acceptTransferMode(sc);
        String pinNumber = acceptPinNumber(sc, tv);

        return new TransferDTO(fromAccountNumber, toAccountNumber, transferAmount, transferMode, pinNumber);
    }

    private void displayTransferResponse(TransferResponse response) {
        if (response.getHttpStatusCode() != 200) {
            return;
        }

        var dto = response.getTransferDTO();
        System.out.println("\n Transfer Transaction Status ");
        System.out.println("------------------------------------\n");
        System.out.println("Message : " + response.getMessage());
        System.out.println("From Account : " + dto.getFromAccountNumber());
        System.out.println("To Account : " + dto.getToAccountNumber());
        System.out.println("Amount Transferred : " + dto.getTransferAmount());
        System.out.println("Transfer Mode : " + dto.getTransferMode());
        System.out.println("New Balance : " + dto.getNewBalance());

        if (dto.getMinimumBalanceWarning()) {
            System.out.println(
                    "Warning: Your balance has dropped below the minimum balance for your privilege tier.");
        }
        System.out.println("------------------------------------\n");
    }

    private WithdrawDTO acceptWithdrawDetails(Scanner sc) {
        var tv = new TransactionValidator();

        String accountNumber = acceptAccountNumber(sc, tv, "Enter your account number: ");
        String pinNumber = acceptPinNumber(sc, tv);
        double withdrawAmount = acceptWithdrawAmount(sc, tv);

        return new WithdrawDTO(accountNumber, withdrawAmount, pinNumber);
    }

    private DepositDTO acceptDepositDetails(Scanner sc) {
        var tv = new TransactionValidator();

        String accountNumber = acceptAccountNumber(sc, tv, "Enter your account number: ");
        double depositAmount = acceptDepositAmount(sc, tv);

        return new DepositDTO(accountNumber, depositAmount);
    }

    private ViewTransactionsDTO acceptViewTransactionsDetails(Scanner sc) {
        var tv = new TransactionValidator();

        String accountNumber = acceptAccountNumber(sc, tv, "Enter your account number: ");
        String pinNumber = acceptPinNumber(sc, tv);

        return new ViewTransactionsDTO(accountNumber, pinNumber);
    }

    private CloseAccountDTO acceptCloseAccountDetails(Scanner sc) {
        var tv = new TransactionValidator();

        String accountNumber = acceptAccountNumber(sc, tv, "Enter your account number to close: ");
        String pinNumber = acceptPinNumber(sc, tv);

        return new CloseAccountDTO(accountNumber, pinNumber);
    }

    private TransferModeDTO acceptTransferMode(Scanner sc) {
        while (true) {
            System.out.println("Enter transferMode (1: NEFT, 2: IMPS, 3: RTGS):");
            if (sc.hasNextInt()) {
                int transferModeChoice = sc.nextInt();
                sc.nextLine(); // consume newline
                if (transferModeChoice == 1) {
                    return TransferModeDTO.NEFT;
                } else if (transferModeChoice == 2) {
                    return TransferModeDTO.IMPS;
                } else if (transferModeChoice == 3) {
                    return TransferModeDTO.RTGS;
                } else {
                    System.out.println("Enter a valid option (1, 2, or 3).");
                }
            }
            System.out.println("Enter a valid option (1, 2, or 3).");
            sc.nextLine(); // consume bad input
        }
    }

    private String acceptAccountNumber(Scanner sc, TransactionValidator tv, String message) {
        do {
            System.out.print(message);
            String accountNumber = sc.nextLine();
            try {
                tv.validateAccountNumber(accountNumber);
                return accountNumber;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private String acceptPinNumber(Scanner sc, TransactionValidator tv) {
        do {
            System.out.println("Enter your 4-digit PIN: ");
            String pinNumber = sc.nextLine();
            try {
                tv.validatePin(pinNumber);
                return pinNumber;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private double acceptWithdrawAmount(Scanner sc, TransactionValidator tv) {
        while (true) {
            System.out.println("Enter amount to withdraw: ");
            if (sc.hasNextDouble()) {
                double amount = sc.nextDouble();
                try {
                    sc.nextLine();
                    tv.validateWithdrawAmount(amount);
                    return amount;
                } catch (InvalidInputException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private double acceptTransferAmount(Scanner sc, TransactionValidator tv) {
        while (true) {
            System.out.println("Enter amount to transfer: ");
            if (sc.hasNextDouble()) {
                double amount = sc.nextDouble();
                try {
                    sc.nextLine();
                    tv.validateWithdrawAmount(amount);
                    return amount;
                } catch (InvalidInputException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private double acceptDepositAmount(Scanner sc, TransactionValidator tv) {
        while (true) {
            System.out.println("Enter amount to deposit: ");
            if (sc.hasNextDouble()) {
                double amount = sc.nextDouble();
                try {
                    sc.nextLine();
                    tv.validateDepositAmount(amount);
                    return amount;
                } catch (InvalidInputException e) {
                    System.out.println(e.getMessage());
                }
            } else {
                System.out.println("Please enter a valid numeric amount.");
                sc.nextLine(); // consume bad input
            }
        }
    }

    private void displayWithdrawResponse(WithdrawResponse response) {
        var dto = response.getWithdrawDTO();
        System.out.println("\n Transaction Status ");
        System.out.println("------------------------------------\n");
        System.out.println("Message : " + response.getMessage());
        if (response.getHttpStatusCode() == 200) {
            System.out.println("New Balance : " + dto.getNewBalance());
            if (response.getWithdrawDTO().getMinimumBalanceWarning()) {
                System.out.println(
                        "Warning: Your balance has dropped below the minimum balance for your privilege tier.");
            }
        }
        System.out.println("------------------------------------\n");
    }

    private void displayDepositResponse(DepositResponse response) {
        var dto = response.getDepositDTO();
        System.out.println("\n Deposit Status ");
        System.out.println("------------------------------------\n");
        System.out.println("Message : " + response.getMessage());
        if (response.getHttpStatusCode() == 200) {
            System.out.println("New Balance : " + response.getNewBalance());
        }
        System.out.println("------------------------------------\n");
    }

    private void displayViewTransactionsResponse(ViewTransactionsResponse response) {
        List<Transaction> transactions = response.getTransactions();
        
        System.out.println("\n--- Transaction History for Account: " + response.getViewTransactionsDTO().getAccountNumber() + " ---");
        
        if (transactions == null || transactions.isEmpty()) {
            System.out.println("No transactions found for this account.");
            System.out.println("------------------------------------------------------------------------------------------------------------------\n");
            return;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        System.out.printf("%-20s | %-15s | %-10s | %-15s | %-35s\n", "Date & Time", "Type", "Amount", "Balance", "Description");
        System.out.println("------------------------------------------------------------------------------------------------------------------");
        for (Transaction t : transactions) {
            System.out.printf("%-20s | %-15s | %-10.2f | %-15.2f | %-35s\n",
                    t.getTimestamp().format(formatter),
                    t.getType(),
                    t.getAmount(),
                    t.getBalanceAfter(),
                    t.getDescription());
        }
        System.out.println("------------------------------------------------------------------------------------------------------------------\n");
    }
}
