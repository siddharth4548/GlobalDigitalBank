package com.gdb.ui;

import com.gdb.controllers.AccountController;
import com.gdb.dtos.GenderDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.dtos.PrivilegeDTO;
import com.gdb.utils.AccountValidator;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * AccountUI
 */
public class AccountUI {

    private static class CommonAccountInfo {
        String name;
        double initialAmount;
        PrivilegeDTO privilege;
        String pin;

        public CommonAccountInfo(String name, double initialAmount, PrivilegeDTO privilege, String pin) {
            this.name = name;
            this.initialAmount = initialAmount;
            this.privilege = privilege;
            this.pin = pin;
        }
    }

    public void openAccount() {
        Scanner sc = new Scanner(System.in);

        // 1. User is asked if they would like to open a "Savings" or "Current" account
        String accountTypeChoice = getUserChoiceForAccountType(sc);

        if (accountTypeChoice.equalsIgnoreCase("Savings")) {
            var savingsAccountDTO = acceptSavingsInformation(sc);
            // In a real application, you would pass savingsAccountDTO to the controller
        } else {
            var currentAccountDTO = acceptCurrentInformation(sc);
            // In a real application, you would pass currentAccountDTO to the controller
        }

        AccountController accountController = new AccountController();
        accountController.openAccount();
    }

    private CommonAccountInfo getCommonInfo(Scanner sc, AccountValidator av) {
        String name = acceptName(sc, av);

        // Initial Amount
        double initialAmount;
        do {
            System.out.println("Enter initial amount: ");
            if (sc.hasNextDouble()) {
                initialAmount = sc.nextDouble();
                if (av.validateInitialAmount(initialAmount)) {
                    sc.nextLine(); // consume newline
                    break;
                }
            }
            System.out.println("Enter a valid positive initial amount.");
            sc.nextLine(); // Consume bad input
        } while (true);

        // Privilege tier
        PrivilegeDTO privilege = null;
        do {
            System.out.println("Enter the privilege tier (1: SILVER, 2: GOLD, 3: PLATINUM): ");
            if (sc.hasNextInt()) {
                int privChoice = sc.nextInt();
                sc.nextLine(); // consume newline
                switch (privChoice) {
                    case 1:
                        privilege = PrivilegeDTO.SILVER;
                        break;
                    case 2:
                        privilege = PrivilegeDTO.GOLD;
                        break;
                    case 3:
                        privilege = PrivilegeDTO.PLATINUM;
                        break;
                    default:
                        System.out.println("Enter a valid option.");
                        continue;
                }
                break;
            }
            System.out.println("Enter a valid option (1, 2, or 3).");
            sc.nextLine(); // Consume bad input
        } while (true);

        // Accept PIN Number
        String pin;
        do {
            System.out.println("Enter a 4-digit PIN: ");
            pin = sc.nextLine();
            if (av.validatePin(pin)) {
                break;
            }
            System.out.println("PIN must be a valid 4-digit number.");
        } while (true);

        return new CommonAccountInfo(name, initialAmount, privilege, pin);
    }

    private String acceptName(Scanner sc, AccountValidator av) {
        String name;
        do {
            System.out.println("Enter your name: ");
            name = sc.nextLine();
            if (!av.validateName(name)) {
                System.out.println(
                        "Name cannot be null, must be at least 3 characters, and cannot contain special characters or numbers (except . and spaces).");
                continue;
            }
            return name;
        } while (true);
    }

    private OpenSavingsAccountDTO acceptSavingsInformation(Scanner sc) {
        var av = new AccountValidator();
        CommonAccountInfo common = getCommonInfo(sc, av);

        // Accept phone number
        String phoneNumber;
        do {
            System.out.println("Enter your phone number (10 digits): ");
            phoneNumber = sc.nextLine();
            if (!av.validatePhoneNumber(phoneNumber)) {
                System.out.println("Phone number must be a valid 10-digit number.");
                continue;
            }
            break;
        } while (true);

        // Accept Gender
        GenderDTO gender = null;
        do {
            System.out.println("Enter your gender (1: Male, 2: Female, 3: Other):");
            if (sc.hasNextInt()) {
                int genderChoice = sc.nextInt();
                sc.nextLine(); // consume newline
                switch (genderChoice) {
                    case 1:
                        gender = GenderDTO.MALE;
                        break;
                    case 2:
                        gender = GenderDTO.FEMALE;
                        break;
                    case 3:
                        gender = GenderDTO.OTHER;
                        break;
                    default:
                        System.out.println("Enter a valid option");
                        continue;
                }
                break;
            }
            System.out.println("Enter a valid option (1, 2, or 3).");
            sc.nextLine(); // Consume bad input
        } while (true);

        // Accept DOB
        LocalDate dob = null;
        do {
            System.out.println("Enter your date of birth (dd/MM/yyyy): ");
            String inputDate = sc.nextLine();
            try {
                dob = LocalDate.parse(inputDate, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                break;
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use dd/MM/yyyy.");
            }
        } while (true);

        // Aadhar Number
        String aadharNumber;
        do {
            System.out.println("Enter your Aadhar number (12 digits): ");
            aadharNumber = sc.nextLine();
            if (!av.validateAadharNumber(aadharNumber)) {
                System.out.println("Aadhar number must be a valid 12-digit number.");
                continue;
            }
            break;
        } while (true);

        return new OpenSavingsAccountDTO(common.name, phoneNumber, gender, dob, aadharNumber, common.initialAmount,
                common.privilege, common.pin);
    }

    private OpenCurrentAccountDTO acceptCurrentInformation(Scanner sc) {
        var av = new AccountValidator();
        CommonAccountInfo common = getCommonInfo(sc, av);

        // Company Name
        String companyName;
        do {
            System.out.println("Enter company name: ");
            companyName = sc.nextLine();
            if (av.validateCompanyName(companyName)) {
                break;
            }
            System.out.println(
                    "Company name cannot be null, must be at least 3 characters, and cannot contain special characters (except . and spaces).");
        } while (true);

        // CID
        String cid;
        do {
            System.out.println("Enter Company ID (CID): ");
            cid = sc.nextLine();
            if (av.validateCID(cid)) {
                break;
            }
            System.out.println("CID cannot be null and cannot contain special characters.");
        } while (true);

        // Company Registration Number
        String companyRegistrationNumber;
        do {
            System.out.println("Enter Company Registration Number (12 digits): ");
            companyRegistrationNumber = sc.nextLine();
            if (av.validateCompanyRegistrationNumber(companyRegistrationNumber)) {
                break;
            }
            System.out.println("Company Registration Number must be a valid 12-digit number.");
        } while (true);

        // Company Website URL
        String companyWebsiteURL;
        do {
            System.out.println("Enter Company Website URL (e.g., https://example.com): ");
            companyWebsiteURL = sc.nextLine();
            if (av.validateWebsiteURL(companyWebsiteURL)) {
                break;
            }
            System.out.println("Company Website URL must start with http:// or https://");
        } while (true);

        return new OpenCurrentAccountDTO(common.name, common.privilege, common.pin, common.initialAmount, companyName,
                companyWebsiteURL, companyRegistrationNumber);
    }

    private String getUserChoiceForAccountType(Scanner sc) {
        do {
            System.out.println("Choose an Account type (Savings/Current): ");
            String choice = sc.nextLine();
            if (choice.equalsIgnoreCase("Savings") || choice.equalsIgnoreCase("Current")) {
                return choice;
            }
            System.out.println("Enter valid account type.");
        } while (true);
    }
}
