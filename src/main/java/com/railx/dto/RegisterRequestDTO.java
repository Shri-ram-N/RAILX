package com.railx.dto;

import java.time.LocalDate;

import com.railx.model.enums.Gender;

public class RegisterRequestDTO {
    private final String email;
    private final String password;
    private final String fullName;
    private final LocalDate dateOfBirth;
    private final Gender gender;
    private final String phone;

    public RegisterRequestDTO(String email, String password, String fullName,LocalDate dateOfBirth, Gender gender, String phone) {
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

    public String getPassword() {
        return password;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public String getPhone() {
        return phone;
    }
}
