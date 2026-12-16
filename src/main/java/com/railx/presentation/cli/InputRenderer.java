package com.railx.presentation.cli;

import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

public class InputRenderer {
    private final LineReader reader;
    private final Terminal terminal;

    public InputRenderer(LineReader reader) {
        this.reader = reader;
        this.terminal = reader.getTerminal();
    }

    public String readText(String message) {
        return reader.readLine(message + ": ");
    }

    public String readPassword(String message) {
        return reader.readLine(message + ": ", '*');
    }

    public String readRequiredText(String message) {
        while (true) {
            String value = readText(message).trim();
            if (!value.isEmpty()) return value;
            printMessage("This field cannot be empty. Try again.");
        }
    }

    public String readEmail() {
        while (true) {
            String email = readRequiredText("Email").toLowerCase().trim();

            if (email.length() > 150) {
                printMessage("Email cannot exceed 150 characters.");
                continue;
            }

            if (email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) return email;
            printMessage("Please enter a valid email address.");
        }
    }

    public String readRequiredPassword(String message) {
        while (true) {
            String password = readPassword(message);

            if (password != null && !password.isBlank()) return password;
            printMessage("Password cannot be empty. Try again.");
        }
    }

    public String readRegistrationPassword() {
        while (true) {
            String password = readRequiredPassword("Password");

            if (password.length() < 8 || password.length() > 128) {
                printMessage("Password must contain 8 to 128 characters.");
                continue;
            }

            if (!password.matches(".*[A-Z].*")) {
                printMessage("Password must contain at least one uppercase letter.");
                continue;
            }

            if (!password.matches(".*[a-z].*")) {
                printMessage("Password must contain at least one lowercase letter.");
                continue;
            }

            if (!password.matches(".*[0-9].*")) {
                printMessage("Password must contain at least one digit.");
                continue;
            }

            if (!password.matches(".*[@#$%^&+=!].*")) {
                printMessage("Password must contain at least one special character (@#$%^&+=!).");
                continue;
            }

            return password;
        }
    }

    public void printMessage(String message) {
        reader.printAbove(message);
    }

    public void startNewLine() {
        terminal.writer().println();
        terminal.writer().flush();
    }
}
