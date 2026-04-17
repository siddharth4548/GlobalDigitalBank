package com.gdb.responses;

import java.time.LocalDate;
import com.gdb.dtos.GenderDTO;
import com.gdb.dtos.PrivilegeDTO;

public class OpenSavingsAccountResponse extends OpenAccountResponse {
    private LocalDate dateOfBirth;
    private GenderDTO gender;
    private String phoneNumber;
    private String aadharNumber; // https://aadhar-service.vercel.app/docs

    public OpenSavingsAccountResponse(
            String accountNumber,
            String name,
            String phoneNumber,
            GenderDTO gender,
            LocalDate dateOfBirth,
            String aadharNumber,
            double initialAmount,
            PrivilegeDTO privilegeDTO,
            String pinNumber) {

        super(accountNumber, name, privilegeDTO, pinNumber, initialAmount);
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.phoneNumber = phoneNumber;
        this.aadharNumber = aadharNumber;

    }

    public String getAadharNumber() {
        return aadharNumber;
    }

    public void setAadharNumber(String aadharNumber) {
        this.aadharNumber = aadharNumber;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public GenderDTO getGender() {
        return gender;
    }

    public void setGender(GenderDTO gender) {
        this.gender = gender;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
