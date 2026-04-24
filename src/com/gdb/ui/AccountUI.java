package com.gdb.ui;

import com.gdb.controllers.IAccountController;
import com.gdb.dtos.GenderDTO;
import com.gdb.dtos.OpenAccountDTO;
import com.gdb.dtos.OpenCurrentAccountDTO;
import com.gdb.dtos.OpenSavingsAccountDTO;
import com.gdb.dtos.PrivilegeDTO;
import com.gdb.dtos.responses.OpenAccountResponse;
import com.gdb.exceptions.InvalidInputException;
import com.gdb.utils.AccountValidator;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.List;
import com.gdb.models.Account;

/**
 * AccountUI
 */
public class AccountUI {
    private IAccountController accountController;
    private AccountValidator validator;

    public AccountUI(IAccountController accountController) {
        this.accountController = accountController;
        this.validator = new AccountValidator();
    }

    public void openAccount() {
        Scanner sc = new Scanner(System.in);

        // User is asked if they would like to open a "Savings" or "Current" account
        String accountTypeChoice = getUserChoiceForAccountType(sc);

        // Based on the choice, the user will be asked to enter information related to
        // respective account.
        OpenAccountDTO openAccountDto = null;
        if (accountTypeChoice.equalsIgnoreCase("Savings")) {
            openAccountDto = acceptSavingsInformation(sc);
        } else {
            openAccountDto = acceptCurrentInformation(sc);
        }

        var response = accountController.openAccount(openAccountDto);
        if (response == null) {
            System.out.println("Error: No response from server.");
            return;
        }

        if (response.getHttpStatusCode() != 200) {
            System.out.println("Account opening failed.");
            System.out.println("Details: " + response.getMessage());
            return;
        }

        displayAccountResponse(response.getOpenAccountDTO());
    }

    public void displayAccountResponse(OpenAccountDTO responseDTO) {
        System.out.println("\n Account Created Successfully ");
        System.out.println("------------------------------------\n");
        System.out.println("Account #      : " + responseDTO.getAccountNumber());
        System.out.println("Name           : " + responseDTO.getName());
        System.out.println("Privilege      : " + responseDTO.getPrivilegeDTO());
        System.out.println("Initial Amount : " + responseDTO.getInitialAmount());
        if (responseDTO instanceof OpenSavingsAccountDTO) {
            OpenSavingsAccountDTO savings = (OpenSavingsAccountDTO) responseDTO;
            System.out.println("Type          : Savings");
            System.out.println("DOB           : " + savings.getDateOfBirth());
            System.out.println("Gender        : " + savings.getGenderDTO());
            System.out.println("Phone         : " + savings.getPhoneNumber());
            System.out.println("Aadhar Number : " + savings.getAadharNumber());
        } else if (responseDTO instanceof OpenCurrentAccountDTO) {
            OpenCurrentAccountDTO current = (OpenCurrentAccountDTO) responseDTO;
            System.out.println("Type          : Current");
            System.out.println("Company       : " + current.getCompanyName());
            System.out.println("Website       : " + current.getWebsiteURL());
            System.out.println("Registration #: " + current.getRegistrationNumber());
        }
        System.out.println("------------------------------------\n");
    }

    public void viewAllAccounts() {
        List<Account> accounts = accountController.getAllAccounts();
        if (accounts == null || accounts.isEmpty()) {
            System.out.println("\nNo accounts found in the system.\n");
            return;
        }

        System.out.println("\n--- All Accounts Dashboard ---");
        System.out.printf("%-15s | %-20s | %-10s | %-10s\n", "Account Number", "Name", "Balance", "Status");
        System.out.println("------------------------------------------------------------------");
        for (Account acc : accounts) {
            String status = acc.isActive() ? "Active" : "Closed";
            System.out.printf("%-15s | %-20s | %-10.2f | %-10s\n",
                    acc.getAccountNumber(), acc.getName(), acc.getBalance(), status);
        }
        System.out.println("------------------------------------------------------------------\n");
    }

    //
    // HELPERS
    //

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

    private OpenSavingsAccountDTO acceptSavingsInformation(Scanner sc) {
        String name = acceptName(sc);
        PrivilegeDTO privilege = acceptPrivilege(sc);
        double initialAmount = acceptInitialAmount(sc, privilege);

        // Savings specific info
        String phoneNumber = acceptPhoneNumber(sc);
        GenderDTO gender = acceptGender(sc);
        LocalDate dob = acceptDateOfBirth(sc);
        String aadharNumber = acceptAadharNumber(sc);

        // PIN at the end
        String pin = acceptPin(sc);

        return new OpenSavingsAccountDTO(name, phoneNumber, gender, dob, aadharNumber, initialAmount,
                privilege, pin);
    }

    private OpenCurrentAccountDTO acceptCurrentInformation(Scanner sc) {
        String name = acceptName(sc);
        PrivilegeDTO privilege = acceptPrivilege(sc);
        double initialAmount = acceptInitialAmount(sc, privilege);

        // Current specific info
        String companyName = acceptCompanyName(sc);
        String cid = acceptCID(sc);
        String registrationNumber = acceptRegistrationNumber(sc);
        String websiteURL = acceptWebsiteURL(sc);

        // PIN at the end
        String pin = acceptPin(sc);

        return new OpenCurrentAccountDTO(name, privilege, pin, initialAmount, companyName,
                websiteURL, registrationNumber);
    }

    //
    // PRIVATE INPUT METHODS
    //

    private String acceptName(Scanner sc) {
        do {
            System.out.println("Enter your name: ");
            String name = sc.nextLine();
            try {
                validator.validateName(name);
                return name;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private PrivilegeDTO acceptPrivilege(Scanner sc) {
        do {
            System.out.println("Enter the privilege tier (1: SILVER, 2: GOLD, 3: PLATINUM): ");
            if (sc.hasNextInt()) {
                int privChoice = sc.nextInt();
                sc.nextLine(); // consume newline
                switch (privChoice) {
                    case 1:
                        return PrivilegeDTO.SILVER;
                    case 2:
                        return PrivilegeDTO.GOLD;
                    case 3:
                        return PrivilegeDTO.PLATINUM;
                    default:
                        System.out.println("Enter a valid option.");
                        continue;
                }
            }
            System.out.println("Enter a valid option (1, 2, or 3).");
            sc.nextLine(); // Consume bad input
        } while (true);
    }

    private double acceptInitialAmount(Scanner sc, PrivilegeDTO privilege) {
        do {
            System.out.println("Enter initial amount: ");
            if (sc.hasNextDouble()) {
                double amount = sc.nextDouble();
                sc.nextLine(); // consume newline
                try {
                    validator.validateInitialAmount(amount);
                    validator.validateMinimumBalance(privilege, amount);
                    return amount;
                } catch (InvalidInputException e) {
                    System.out.println(e.getMessage());
                }
            } else {
                System.out.println("Enter a valid positive initial amount.");
                sc.nextLine(); // Consume bad input
            }
        } while (true);
    }

    private String acceptPin(Scanner sc) {
        do {
            System.out.println("Enter a 4-digit PIN: ");
            String pin = sc.nextLine();
            try {
                validator.validatePin(pin);
                return pin;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private String acceptPhoneNumber(Scanner sc) {
        do {
            System.out.println("Enter your phone number (10 digits): ");
            String phoneNumber = sc.nextLine();
            try {
                validator.validatePhoneNumber(phoneNumber);
                return phoneNumber;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private GenderDTO acceptGender(Scanner sc) {
        do {
            System.out.println("Enter your gender (1: Male, 2: Female, 3: Other):");
            if (sc.hasNextInt()) {
                int genderChoice = sc.nextInt();
                sc.nextLine(); // consume newline
                switch (genderChoice) {
                    case 1:
                        return GenderDTO.MALE;
                    case 2:
                        return GenderDTO.FEMALE;
                    case 3:
                        return GenderDTO.OTHER;
                    default:
                        System.out.println("Enter a valid option");
                        continue;
                }
            }
            System.out.println("Enter a valid option (1, 2, or 3).");
            sc.nextLine(); // Consume bad input
        } while (true);
    }

    private LocalDate acceptDateOfBirth(Scanner sc) {
        do {
            System.out.println("Enter your date of birth (dd/MM/yyyy): ");
            String inputDate = sc.nextLine();
            try {
                return LocalDate.parse(inputDate, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use dd/MM/yyyy.");
            }
        } while (true);
    }

    private String acceptAadharNumber(Scanner sc) {
        do {
            System.out.println("Enter your Aadhar number (12 digits): ");
            String aadharNumber = sc.nextLine();
            try {
                validator.validateAadharNumber(aadharNumber);
                return aadharNumber;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private String acceptCompanyName(Scanner sc) {
        do {
            System.out.println("Enter company name: ");
            String companyName = sc.nextLine();
            try {
                validator.validateCompanyName(companyName);
                return companyName;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private String acceptCID(Scanner sc) {
        do {
            System.out.println("Enter Company ID (CID): ");
            String cid = sc.nextLine();
            try {
                validator.validateCID(cid);
                return cid;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private String acceptRegistrationNumber(Scanner sc) {
        do {
            System.out.println("Enter Company Registration Number: ");
            String regNum = sc.nextLine();
            try {
                validator.validateCompanyRegistrationNumber(regNum);
                return regNum;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }

    private String acceptWebsiteURL(Scanner sc) {
        do {
            System.out.println("Enter Company Website URL: ");
            String websiteURL = sc.nextLine();
            try {
                validator.validateWebsiteURL(websiteURL);
                return websiteURL;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);
    }
}
