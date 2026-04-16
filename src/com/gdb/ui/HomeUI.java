package com.gdb.ui;

import java.util.Scanner;

/**
 * HomeUI
 */
public class HomeUI {
    public void showUI() {
        Scanner sc = new Scanner(System.in);
        int selection = 0;

        AccountUI accountUI = new AccountUI();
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

            selection = getUserSelection(sc);
            switch (selection) {
                case 2:
                    accountUI.openAccount();
                    break;
                case 1:
                case 3:
                case 4:
                case 5:
                case 6:
                case 7:
                    System.out.println("Unimplemented");
                    selection = 0;
                    break;
                default:
                    System.out.println("Invalid option");
            }
        } while (selection == 0);
        sc.close();
    }

    private int getUserSelection(Scanner sc) {
        return sc.nextInt();
    }
}
