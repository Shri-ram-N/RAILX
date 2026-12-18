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
import com.railx.service.auth.PasswordResetService;
import com.railx.util.DateFormats;

public class AuthMenu {
    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;


    public AuthMenu(AuthService authService,PasswordResetService passwordResetService, MenuRenderer menuRenderer, InputRenderer inputRenderer) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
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

    public void showForgotPassword() {
        try {
            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("FORGOT PASSWORD"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("");

            String email = inputRenderer.readEmail();

            passwordResetService.requestPasswordReset(email);

            inputRenderer.printMsg("");
            inputRenderer.printMsg("If the account exists and is eligible, an OTP will be sent to its registered email.");
            inputRenderer.printMsg("");

            boolean verified = false;
            int maxAttempts = 5;

            for (int attempt=1;attempt<=maxAttempts;attempt++) {
                String otp = inputRenderer.readRequiredText("Enter 6-digit OTP");
                verified = passwordResetService.verifyOtp(email, otp);

                if (verified) {
                    inputRenderer.printMsg("OTP verified successfully!");
                    break;
                }

                int remainingAttempts = maxAttempts - attempt;

                if (remainingAttempts == 0) {
                    inputRenderer.printMsg("");
                    inputRenderer.printMsg("Maximum OTP attempts reached. Please restart password reset.");
                    inputRenderer.printMsg("");
                }
                else {
                    inputRenderer.printMsg("");
                    inputRenderer.printMsg("Invalid or expired OTP. Attempts remaining: " + remainingAttempts);
                    inputRenderer.printMsg("");
                }
            }

            String password = inputRenderer.readRegistrationPassword("New password");
            String confirmPassword = inputRenderer.readRequiredPassword("Confirm new password");

            if (!password.equals(confirmPassword)) {
                inputRenderer.printMsg("Passwords do not match. Please restart the password reset process.");
                return;
            }

            passwordResetService.resetPassword(email, password);

            inputRenderer.printMsg("");
            inputRenderer.printMsg("Password reset successfully!");
            inputRenderer.printMsg("You can now log in using your new password.");
            inputRenderer.printMsg("");

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("");
            inputRenderer.printMsg("Password reset failed.");
            inputRenderer.printMsg("");
        }
    }

    private LocalDate readDateOfBirth() {
        while (true) {
            String value = inputRenderer.readRequiredText("Date of birth (DD-MM-YYYY)");

            try {
                LocalDate dob = LocalDate.parse(value, DateFormats.DATE);

                if (dob.isAfter(LocalDate.now())) {
                    inputRenderer.printMsg("Date of birth cannot be in the future.");
                    continue;
                }

                return dob;
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use DD-MM-YYYY format.");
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
