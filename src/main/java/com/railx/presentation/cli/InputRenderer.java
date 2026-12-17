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
            String value = readText(message);
            if (value != null && !value.isBlank()) return value.trim();
            printMsg("This field cannot be empty. Try again.");
        }
    }

    public String readRequiredPassword(String message) {
        while (true) {
            String password = readPassword(message);
            if (password != null && !password.isBlank()) return password;
            printMsg("Password cannot be empty. Try again.");
        }
    }

    public String readEmail() {
        while (true) {
            String email = readRequiredText("Email").toLowerCase();

            if (email.length() > 150) {
                printMsg("Email cannot exceed 150 characters.");
                continue;
            }

            if (email.matches(
                    "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                return email;
            }

            printMsg("Please enter a valid email address.");
        }
    }

    public String readRegistrationPassword(String message) {
        while (true) {
            String password = readPassword(message);

            if (password == null || password.isBlank()) {
                printMsg("Password cannot be empty. Try again.");
                continue;
            }

            if (password.length() < 8 || password.length() > 128) {
                printMsg("Password must contain 8 to 128 characters.");
                continue;
            }

            if (!password.matches(".*[A-Z].*")) {
                printMsg("Password must contain at least one uppercase letter.");
                continue;
            }

            if (!password.matches(".*[a-z].*")) {
                printMsg("Password must contain at least one lowercase letter.");
                continue;
            }

            if (!password.matches(".*[0-9].*")) {
                printMsg("Password must contain at least one digit.");
                continue;
            }

            if (!password.matches(".*[@#$%^&+=!].*")) {
                printMsg("Password must contain at least one special character (@#$%^&+=!).");
                continue;
            }

            return password;
        }
    }

    public void printMsg(String message) {
        reader.printAbove(message);
    }

    public void startNewLine() {
        terminal.writer().println();
        terminal.writer().flush();
    }
}
