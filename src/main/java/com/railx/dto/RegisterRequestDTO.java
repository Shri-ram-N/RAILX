package com.railx.dto;

import java.time.LocalDate;

import com.railx.model.enums.Gender;

public class RegisterRequestDTO {
    private String email;
    private String password;
    private String fullName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String phone;

    public RegisterRequestDTO() {
    }

    public RegisterRequestDTO(String email, String password, String fullName, LocalDate dateOfBirth, Gender gender, String phone) {
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
