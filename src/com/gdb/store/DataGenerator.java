package com.gdb.store;

import com.gdb.models.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DataGenerator
 *
 * Generates 10,000 realistic seed accounts (7,000 Savings + 3,000 Current)
 * for the GlobalDigitalBank in-memory store.
 *
 * Rules:
 *  - Account numbers: 10001 – 20000 (no collision with the 1000–2025 range seeded in AccountStore)
 *  - ~90% of accounts are ACTIVE, ~10% are INACTIVE (closed)
 *  - Privileges distributed: 50% SILVER, 30% GOLD, 20% PLATINUM
 *  - Balances are realistic and above minimum privilege thresholds
 *  - All Aadhar numbers are unique (prefix 7xxx xxxxxxxx)
 *  - All company registration numbers are unique (Uxxxxx format)
 *  - PINs cycle through a realistic pool (no plain-text security in scope here)
 */
public class DataGenerator {

    /** Utility class — do not instantiate (SonarQube S1118) */
    private DataGenerator() {}

    // ── Name pools ─────────────────────────────────────────────────────────────

    private static final String[] FIRST_NAMES = {
        "Aarav", "Aditya", "Akash", "Alok", "Amit", "Amitabh", "Ananya", "Anjali",
        "Ankit", "Ansh", "Arjun", "Aryan", "Ashish", "Ashok", "Avni", "Ayaan",
        "Bhavna", "Chirag", "Deepak", "Deepika", "Dev", "Dhruv", "Divya", "Gaurav",
        "Geeta", "Girish", "Harsha", "Himani", "Ishaan", "Jatin", "Jaya", "Kabir",
        "Kajal", "Karan", "Kavya", "Kedar", "Komal", "Krishna", "Kunal", "Lakshmi",
        "Manish", "Manisha", "Maya", "Meena", "Mihir", "Mohit", "Monika", "Mukesh",
        "Naresh", "Neha", "Nilesh", "Nisha", "Nitin", "Om", "Pallavi", "Pankaj",
        "Payal", "Pooja", "Pradeep", "Prajwal", "Pranav", "Prashant", "Pratik",
        "Priya", "Rahul", "Raj", "Rajesh", "Rakesh", "Ramesh", "Ravi", "Rohit",
        "Rohan", "Ruchi", "Sachin", "Sahil", "Saloni", "Sanjay", "Sangeeta",
        "Sara", "Sarthak", "Seema", "Shikha", "Shivam", "Shweta", "Siddharth",
        "Simran", "Sneha", "Soham", "Sonia", "Suresh", "Swati", "Tanvi", "Tarun",
        "Uday", "Usha", "Varun", "Vikas", "Vikram", "Vinod", "Vishal", "Yash"
    };

    private static final String[] LAST_NAMES = {
        "Agarwal", "Agrawal", "Arora", "Bajaj", "Bansal", "Bhat", "Bhatt",
        "Bose", "Chadha", "Chaturvedi", "Chopra", "Das", "Dave", "Desai",
        "Deshpande", "Dey", "Dixit", "Dubey", "Dutt", "Gandhi", "Ghosh",
        "Goyal", "Gupta", "Iyer", "Jain", "Jaiswal", "Jha", "Joshi", "Kapoor",
        "Kaur", "Khanna", "Kulkarni", "Kumar", "Lal", "Malhotra", "Mehta",
        "Menon", "Mishra", "Mittal", "Mukherjee", "Nair", "Naik", "Nanda",
        "Pandey", "Patel", "Patil", "Prasad", "Pillai", "Rao", "Rastogi",
        "Reddy", "Roy", "Saxena", "Sen", "Sethi", "Shah", "Sharma", "Shukla",
        "Singh", "Sinha", "Srivastava", "Tiwari", "Trivedi", "Upadhyay",
        "Varma", "Verma", "Yadav"
    };

    private static final String[] COMPANY_PREFIXES = {
        "Tech", "Infra", "Global", "Future", "Smart", "Rapid", "Prime", "Alpha",
        "Apex", "Next", "Blue", "Green", "Nova", "Sigma", "Delta", "Orion",
        "Zenith", "Vertex", "Core", "Bright", "Swift", "Eagle", "Titan", "Stone"
    };

    private static final String[] COMPANY_SUFFIXES = {
        "Solutions", "Technologies", "Enterprises", "Services", "Systems",
        "Innovations", "Industries", "Ventures", "Consulting", "Analytics",
        "Digital", "Networks", "Logistics", "Finance", "Commerce"
    };

    private static final String[] STATES = {
        "TN", "MH", "KA", "DL", "UP", "GJ", "WB", "RJ", "HR", "MP"
    };

    private static final String[] PINS = {
        "1234", "2345", "3456", "4567", "5678", "6789", "7890", "8901", "9012", "0123"
    };

    // ── Public entry point ─────────────────────────────────────────────────────

    /**
     * Generates 10,000 accounts and adds them to the provided list.
     * - 7,000 SavingsAccounts  (accounts 10001 – 17000)
     * - 3,000 CurrentAccounts  (accounts 17001 – 20000)
     */
    public static void generate(List<Account> accounts, int count) {
        int savingsCount = (int) (count * 0.7);
        int currentCount = count - savingsCount;
        generateSavingsAccounts(accounts, savingsCount, 10_001);
        generateCurrentAccounts(accounts, currentCount, 10_001 + savingsCount);
    }

    // ── Savings generation ─────────────────────────────────────────────────────

    private static void generateSavingsAccounts(List<Account> accounts, int count, int startAccNum) {
        int fnLen = FIRST_NAMES.length;
        int lnLen = LAST_NAMES.length;

        for (int i = 0; i < count; i++) {
            int accNum = startAccNum + i;

            String name   = FIRST_NAMES[i % fnLen] + " " + LAST_NAMES[(i * 7 + 3) % lnLen];
            double balance = computeSavingsBalance(i);
            Privilege privilege = computePrivilege(i);
            String pin  = PINS[i % PINS.length];
            LocalDate dob = LocalDate.of(
                    1960 + (i % 45),       // birth years 1960–2004  (age 22–66)
                    (i % 12) + 1,
                    (i % 28) + 1);
            Gender gender = Gender.values()[i % Gender.values().length];
            String phone  = "9" + String.format("%09d", (700_000_000 + i));
            // Unique Aadhar: prefix 7, then 11 digits derived from index
            String aadhar = "7" + String.format("%011d", (long)(10_000_000_000L + i));

            SavingsAccount sa = new SavingsAccount(
                    String.valueOf(accNum), name, balance, privilege,
                    pin, dob, gender, phone, aadhar);

            boolean active = (i % 10 != 0);   // 90% active, 10% closed
            setStatus(sa, active, i);
            accounts.add(sa);
        }
    }

    // ── Current generation ─────────────────────────────────────────────────────

    private static void generateCurrentAccounts(List<Account> accounts, int count, int startAccNum) {
        int pfLen = COMPANY_PREFIXES.length;
        int sfLen = COMPANY_SUFFIXES.length;
        int stLen = STATES.length;

        for (int i = 0; i < count; i++) {
            int accNum = startAccNum + i;

            String companyName = COMPANY_PREFIXES[i % pfLen]
                    + " " + COMPANY_SUFFIXES[(i * 3 + 1) % sfLen]
                    + " Pvt Ltd";

            double balance   = computeCurrentBalance(i);
            Privilege privilege = computePrivilege(i);
            String pin       = PINS[i % PINS.length];
            String website   = "https://www." + COMPANY_PREFIXES[i % pfLen].toLowerCase()
                    + (i + 1) + "corp.com";

            // Unique company registration number: U + 5 digits + STATE + year + PLC + 6 digits
            String state = STATES[i % stLen];
            int year = 2015 + (i % 10);
            String regNum = "U" + String.format("%05d", i + 1)
                    + state + year + "PLC" + String.format("%06d", i + 1);

            // Authorised signatory name
            String signatoryName = FIRST_NAMES[i % FIRST_NAMES.length]
                    + " " + LAST_NAMES[(i * 5 + 1) % LAST_NAMES.length];

            CurrentAccount ca = new CurrentAccount(
                    String.valueOf(accNum), signatoryName, balance, privilege,
                    pin, companyName, website, regNum);

            boolean active = (i % 10 != 0);
            setStatus(ca, active, i);
            accounts.add(ca);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    /**
     * Distribute privileges: 50% SILVER, 30% GOLD, 20% PLATINUM
     */
    private static Privilege computePrivilege(int i) {
        int mod = i % 10;
        if (mod < 5) return Privilege.SILVER;
        if (mod < 8) return Privilege.GOLD;
        return Privilege.PLATINUM;
    }

    /**
     * Compute a realistic savings balance that stays above the minimum for each privilege.
     * SILVER min = 10,000 | GOLD min = 15,000 | PLATINUM min = 20,000
     */
    private static double computeSavingsBalance(int i) {
        Privilege p = computePrivilege(i);
        double base = switch (p) {
            case SILVER   -> 10_000.0;
            case GOLD     -> 15_000.0;
            case PLATINUM -> 20_000.0;
        };
        // Add a variable top-up so balances are spread (500 – 490,500)
        double topUp = (i % 1_000) * 490.0 + 500.0;
        return Math.round((base + topUp) * 100.0) / 100.0;
    }

    /**
     * Compute a realistic current account balance (₹25,000 – ₹9,975,000)
     */
    private static double computeCurrentBalance(int i) {
        double base  = 25_000.0;
        double topUp = (i % 400) * 24_750.0 + 1_000.0;
        return Math.round((base + topUp) * 100.0) / 100.0;
    }

    /**
     * Set the activation / closure dates on an account.
     * Active accounts: opened 1–730 days ago.
     * Closed accounts: opened 730+ days ago, closed 1–365 days ago.
     */
    private static void setStatus(Account account, boolean active, int i) {
        account.setActive(active);
        if (active) {
            account.setActivatedDate(LocalDateTime.now().minusDays(1 + (i % 730)));
        } else {
            account.setActivatedDate(LocalDateTime.now().minusDays(730 + (i % 365)));
            account.setClosedDate(LocalDateTime.now().minusDays(1 + (i % 365)));
        }
    }
}
