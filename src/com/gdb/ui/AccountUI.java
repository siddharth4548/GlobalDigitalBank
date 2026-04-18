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

/**
 * AccountUI
 */
public class AccountUI {
    private IAccountController accountController;

    public AccountUI(IAccountController accountController) {
        this.accountController = accountController;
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

    //
    // HELPERS
    //
    private String acceptName(Scanner sc, AccountValidator av) {
        do {
            System.out.println("Enter your name: ");
            String name = sc.nextLine();
            try {
                av.validateName(name);
                return name;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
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
            try {
                av.validatePhoneNumber(phoneNumber);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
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
            try {
                av.validateAadharNumber(aadharNumber);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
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
            try {
                av.validateCompanyName(companyName);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);

        // CID
        String cid;
        do {
            System.out.println("Enter Company ID (CID): ");
            cid = sc.nextLine();
            try {
                av.validateCID(cid);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);

        // Company Registration Number
        String companyRegistrationNumber;
        do {
            System.out.println("Enter Company Registration Number: ");
            companyRegistrationNumber = sc.nextLine();
            try {
                av.validateCompanyRegistrationNumber(companyRegistrationNumber);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);

        // Company Website URL
        String companyWebsiteURL;
        do {
            System.out.println("Enter Company Website URL (e.g., https://example.com): ");
            companyWebsiteURL = sc.nextLine();
            try {
                av.validateWebsiteURL(companyWebsiteURL);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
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

    private CommonAccountInfo getCommonInfo(Scanner sc, AccountValidator av) {
        String name = acceptName(sc, av);

        // Privilege tier
        PrivilegeDTO privilege = null;
        do {
            System.out.println("Enter the privilege tier (1: SILVER, 2: GOLD, 3: PLATINUM): ");
            if (sc.hasNextInt()) {
                int privChoice = sc.nextInt();
                sc.nextLine();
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

        // Initial Amount
        double initialAmount = 0;
        do {
            System.out.println("Enter initial amount: ");
            if (sc.hasNextDouble()) {
                initialAmount = sc.nextDouble();
                sc.nextLine();
                try {
                    av.validateInitialAmount(initialAmount);
                    av.validateMinimumBalance(privilege, initialAmount);
                    break;
                } catch (InvalidInputException e) {
                    System.out.println(e.getMessage());
                }
            } else {
                System.out.println("Enter a valid positive initial amount.");
                sc.nextLine(); // Consume bad input
            }
        } while (true);

        // Accept PIN Number
        String pin;
        do {
            System.out.println("Enter a 4-digit PIN: ");
            pin = sc.nextLine();
            try {
                av.validatePin(pin);
                break;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        } while (true);

        return new CommonAccountInfo(name, initialAmount, privilege, pin);
    }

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
}
