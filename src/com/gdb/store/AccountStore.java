package com.gdb.store;

import com.gdb.models.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class AccountStore {
    /*
     * Data Generation Strategy:
     * 1. Some active accounts, some inactive accounts
     * 2. Some savings and current accounts
     * 3. Different privileges.
     * 
     */
    public static final List<Account> blackListedAccounts = new ArrayList<>();
    public static final List<Account> accounts = new ArrayList<>();

    private static final AtomicInteger accountNumberCounter = new AtomicInteger(1026);

    public static String getNextAccountNumber() {
        return String.valueOf(accountNumberCounter.getAndIncrement());
    }

    public static final Set<String> REGISTERED_AADHAAR_NUMBERS = Set.of(
            "600000000001",
            "600000000002",
            "600000000003",
            "600000000004",
            "600000000005",
            "600000000006",
            "600000000007",
            "600000000008",
            "600000000009",
            "600000000010");

    public static final Set<String> REGISTERED_COMPANY_NUMBERS = Set.of(
            "L01111TN2022PLC444333",
            "L10101UP2022PLC000999",
            "L15142UP2020PLC012345",
            "L17110WB2018PLC666777",
            "L18101MH2020PLC222333",
            "U45200HR2023PTC789012",
            "U46100DL2022PTC333444",
            "U51909GJ2022PTC567890",
            "U55101KA2023PTC111000",
            "U72900KA2020PTC123456");

    static {
        for (int i = 1; i <= 25; i++) {
            String accNum = String.valueOf(1000 + i);
            SavingsAccount account = new SavingsAccount(accNum, "User " + i, i * 1000.0,
                    Privilege.values()[i % Privilege.values().length], "1234", LocalDate.of(1990 + (i % 10), 1, 1),
                    Gender.values()[i % Gender.values().length], "900000000" + (i % 10), "60000000000" + (i % 10));
            setAccountStatus(account, i % 5 != 0);
            accounts.add(account);
        }
        for (int i = 1; i <= 25; i++) {
            String accNum = String.valueOf(2000 + i);
            CurrentAccount account = new CurrentAccount(accNum, "Corp " + i, i * 10000.0,
                    Privilege.values()[i % Privilege.values().length], "5678", "Company " + i, "www.c" + i + ".com",
                    "U" + i + "0000000000");
            setAccountStatus(account, i % 5 != 0);
            accounts.add(account);
        }

        // ── Generate 10,000 additional records (7,000 Savings + 3,000 Current) ──────
        // Account numbers 10001–20000. All existing accounts above are untouched.
        DataGenerator.generate(accounts);

        blackListedAccounts.add(createBlacklistedAccount(new SavingsAccount("9999", "Blacklisted User", 0.0,
                Privilege.PLATINUM, "0000", LocalDate.of(1980, 1, 1), Gender.MALE, "0000000000", "600000000010")));
        blackListedAccounts.add(createBlacklistedAccount(new SavingsAccount("9998", "Blacklisted User 2", 0.0,
                Privilege.SILVER, "0000", LocalDate.of(1985, 5, 5), Gender.FEMALE, "0000000001", "600000000009")));
        blackListedAccounts.add(createBlacklistedAccount(new CurrentAccount("9997", "Blacklisted Corp 1", 0.0,
                Privilege.GOLD, "0000", "Bad Corp", "www.bad.com", "L01111TN2022PLC444333")));
        blackListedAccounts.add(createBlacklistedAccount(new SavingsAccount("9996", "Blacklisted User 3", 0.0,
                Privilege.GOLD, "0000", LocalDate.of(1990, 10, 10), Gender.OTHER, "0000000002", "600000000008")));
    }

    private static void setAccountStatus(Account account, boolean active) {
        account.setActive(active);
        account.setActivatedDate(LocalDateTime.now().minusDays(100));
        if (!active) {
            account.setClosedDate(LocalDateTime.now());
        }
    }

    private static Account createBlacklistedAccount(Account account) {
        account.setActive(false);
        account.setActivatedDate(LocalDateTime.now().minusDays(365));
        account.setClosedDate(LocalDateTime.now().minusDays(300));
        return account;
    }
}
