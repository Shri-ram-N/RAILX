package com.railx.presentation.cli;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
            String email = inputRenderer.readRequiredText("Email");
            String password = inputRenderer.readPassword("Password");
            authService.login(email, password);
            inputRenderer.printMessage("");
            inputRenderer.printMessage("Login successful!");
            return true;

        } 
        catch (SQLException | RuntimeException e) {
            inputRenderer.printMessage("");
            inputRenderer.printMessage("Login failed: " + e.getMessage());
            return false;
        }
    }

    private void register() {
        try {
            String fullName = inputRenderer.readRequiredText("Full name");
            String email = inputRenderer.readRequiredText("Email");
            String password = inputRenderer.readPassword("Password");
            LocalDate dateOfBirth = readDateOfBirth();
            Gender gender = readGender();
            String phone = inputRenderer.readText("Phone number").trim();
            if (phone.isEmpty()) phone = null;

            RegisterRequestDTO request = new RegisterRequestDTO(email,password,fullName,dateOfBirth,gender,phone);

            authService.register(request);
            inputRenderer.printMessage("Registration successful!");
            inputRenderer.printMessage("You can now log in.");

        } 
        catch (SQLException | RuntimeException e) {
            inputRenderer.printMessage("Registration failed: " + e.getMessage());
        }
    }

    private LocalDate readDateOfBirth() {
        while (true) {
            String value = inputRenderer.readRequiredText("Date of birth (YYYY-MM-DD)");
            try {
                return LocalDate.parse(value);
            } 
            catch (DateTimeParseException e) {
                inputRenderer.printMessage("Invalid date. Use YYYY-MM-DD format.");
            }
        }
    }

    private Gender readGender() {
        List<MenuOption> options = List.of(new MenuOption("MALE", "Male"), new MenuOption("FEMALE", "Female"),new MenuOption("OTHER", "Other"));
        while (true) {
            try {
                String selected = menuRenderer.showMenu("gender", "SELECT GENDER",options);
                if (selected != null) return Gender.valueOf(selected);

                inputRenderer.printMessage("Please select a gender.");
            } 
            catch (java.io.IOException e) {
                throw new RuntimeException("Unable to display gender menu.", e);
            }
        }
    }
}
