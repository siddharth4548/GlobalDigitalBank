package com.gdb.responses;

import com.gdb.dtos.PrivilegeDTO;

public class OpenCurrentAccountResponse extends OpenAccountResponse {
    private String companyName;
    private String websiteURL;
    private String registrationNumber;

    public OpenCurrentAccountResponse(
            String accountNumber,
            String name,
            PrivilegeDTO privilegeDTO,
            String pinNumber,
            double initialAmount,
            String companyName,
            String websiteURL,
            String registrationNumber) {
        super(accountNumber, name, privilegeDTO, pinNumber, initialAmount);
        this.companyName = companyName;
        this.websiteURL = websiteURL;
        this.registrationNumber = registrationNumber;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getWebsiteURL() {
        return websiteURL;
    }

    public void setWebsiteURL(String websiteURL) {
        this.websiteURL = websiteURL;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }
}
