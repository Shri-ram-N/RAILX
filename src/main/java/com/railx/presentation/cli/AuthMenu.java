package com.railx.presentation.cli;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.railx.dto.RegisterRequestDTO;
import com.railx.model.enums.Gender;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.auth.AuthService;

public class AuthMenu {
    private final AuthService authService;
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;

    public AuthMenu(AuthService authService, MenuRenderer menuRenderer, InputRenderer inputRenderer) {
        this.authService = authService;
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
    }

    public boolean showLogin() {
        return login();
    }

    public void showRegister() {
        register();
    }

    private boolean login() {
        try {
            String email = inputRenderer.readEmail();
            String password = inputRenderer.readRequiredPassword("Password");

            authService.login(email, password);

            inputRenderer.printMsg("");
            inputRenderer.printMsg("Login successful!");
            inputRenderer.printMsg("");
            return true;

        } 
        catch (SQLException | RuntimeException e) {
            inputRenderer.printMsg("");
            inputRenderer.printMsg("Login failed: " + e.getMessage());
            return false;
        }
    }

    private void register() {
        try {
            String fullName = inputRenderer.readRequiredText("Full name");
            String email = inputRenderer.readEmail();

            String password = inputRenderer.readRegistrationPassword("Password");

            LocalDate dateOfBirth = readDateOfBirth();
            Gender gender = readGender();

            String phone = inputRenderer.readText("Phone number");
            phone = (phone == null || phone.isBlank()) ? null : phone.trim();

            RegisterRequestDTO request = new RegisterRequestDTO( email, password,fullName, dateOfBirth, gender, phone);

            authService.register(request);

            inputRenderer.printMsg("Registration successful!");
            inputRenderer.printMsg("You can now log in.");

        } 
        catch (SQLException | RuntimeException e) {
            inputRenderer.printMsg("Registration failed: " + e.getMessage());
        }
    }

    private LocalDate readDateOfBirth() {
        while (true) {
            String value = inputRenderer.readRequiredText("Date of birth (YYYY-MM-DD)");

            try {
                LocalDate dob = LocalDate.parse(value);

                if (dob.isAfter(LocalDate.now())) {
                    inputRenderer.printMsg("Date of birth cannot be in the future.");
                    continue;
                }

                return dob;

            } 
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use YYYY-MM-DD format.");
            }
        }
    }

    private Gender readGender() {
        List<MenuOption> options = new ArrayList<>();
        for (Gender gender : Gender.values()) {
            options.add(new MenuOption(gender.name(), gender.name()));
        }

        while (true) {
            try {
                String selected = menuRenderer.showMenu("gender","SELECT GENDER",options);

                if (selected != null) return Gender.valueOf(selected);
                inputRenderer.printMsg("Please select a gender.");

            } 
            catch (java.io.IOException e) {
                throw new RuntimeException("Unable to display gender menu.", e);
            }
        }
    }
}
