package com.gdb.utils;

import com.gdb.dtos.PrivilegeDTO;

/**
 * AccountValidator
 */
public class AccountValidator {
    // TODO: return exceptions if validation fails
    public boolean validateName(String name) {
        return name != null && name.length() >= 3 && name.matches("[a-zA-Z .]+");
    }

    public boolean validatePhoneNumber(String phoneNumber) {
        return phoneNumber != null && phoneNumber.matches("^\\d{10}$");
    }

    public boolean validateAadharNumber(String aadharNumber) {
        return aadharNumber != null && aadharNumber.matches("^\\d{12}$");
    }

    public boolean validatePin(String pin) {
        return pin != null && pin.matches("^\\d{4}$");
    }

    public boolean validateInitialAmount(double amount) {
        return amount > 0;
    }

    public boolean validateCompanyName(String companyName) {
        return companyName != null && companyName.length() >= 3 && companyName.matches("[a-zA-Z0-9 .]+");
    }

    public boolean validateCID(String cid) {
        return cid != null && cid.matches("[a-zA-Z0-9]+");
    }

    public boolean validateCompanyRegistrationNumber(String regNum) {
        return regNum != null && regNum.matches("^\\d{12}$");
    }

    public boolean validateWebsiteURL(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }

    public boolean validateMinimumBalance(PrivilegeDTO privilege, double amount) {
        if (privilege == null)
            return false;
        switch (privilege) {
            case SILVER:
                return amount >= 5000;
            case GOLD:
                return amount >= 10000;
            case PLATINUM:
                return amount >= 15000;
            default:
                return false;
        }
    }
}
