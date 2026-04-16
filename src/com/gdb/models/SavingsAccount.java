package com.gdb.models;

import java.time.LocalDate;

public class SavingsAccount extends Account {
    private LocalDate dateOfBirth;
    private Gender gender;
    private String phoneNumber;

    public SavingsAccount(String accountNumber, String name, Privilege privilege, String pinNumber, LocalDate dateOfBirth, Gender gender, String phoneNumber) {
        super(accountNumber, name, privilege, pinNumber);
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.phoneNumber = phoneNumber;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
