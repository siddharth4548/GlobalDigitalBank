package com.gdb.ui;

import java.util.Scanner;

/**
 * HomeUI
 */
public class HomeUI {
    private AccountUI accountUI;
    private TransactionUI transactionUI;

    public HomeUI(AccountUI accountUI, TransactionUI transactionUI) {
        this.accountUI = accountUI;
        this.transactionUI = transactionUI;
    }

    public void showUI() {
        Scanner sc = new Scanner(System.in);
        int selection = 0;

        do {
            System.out.println("Choose a service");
            System.out.println("-------------------------");
            System.out.println("1) Dashboard");
            System.out.println("2) Open Account");
            System.out.println("3) Close Account");
            System.out.println("4) View Transactions");
            System.out.println("5) Withdraw");
            System.out.println("6) Deposit");
            System.out.println("7) Transfer");
            System.out.println("8) View All Accounts");
            System.out.println("9) Exit");
            System.out.println("-------------------------");
            System.out.print("Enter choice: ");
            selection = getUserSelection(sc);
            switch (selection) {
                case 2:
                    accountUI.openAccount();
                    selection = 0;
                    break;
                case 5:
                    transactionUI.withdraw();
                    selection = 0;
                    break;
                case 7:
                    transactionUI.transfer();
                    selection = 0;
                    break;
                case 1:
                    System.out.println("Unimplemented");
                    selection = 0;
                    break;
                case 3:
                    transactionUI.closeAccount();
                    selection = 0;
                    break;
                case 4:
                    transactionUI.viewTransactions();
                    selection = 0;
                    break;
                case 6:
                    transactionUI.deposit();
                    selection = 0;
                    break;
                case 8:
                    accountUI.viewAllAccounts();
                    selection = 0;
                    break;
                case 9:
                    System.out.println("Exiting...");
                    break;
                default:
                    System.out.println("Invalid option");
            }
        } while (selection == 0);
        sc.close();
    }

    private int getUserSelection(Scanner sc) {
        if (!sc.hasNextInt()) {
            sc.nextLine(); // consume bad input
        }
        return sc.nextInt();
    }
}
