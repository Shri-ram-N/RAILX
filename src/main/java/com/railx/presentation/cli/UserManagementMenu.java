package com.railx.presentation.cli;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.User;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.user.UserManagementService;

public class UserManagementMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final UserManagementService userManagementService;

    public UserManagementMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, UserManagementService userManagementService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.userManagementService = userManagementService;
    }

    public void show() throws IOException {
        boolean running = true;

        List<MenuOption> options = List.of(
                new MenuOption("view", "View All Users"),
                new MenuOption("block", "Block User"),
                new MenuOption("unblock", "Unblock User"),
                new MenuOption("back", "Back")
        );

        while (running) {
            String selected = menuRenderer.showMenu("userManagementMenu", "USER MANAGEMENT", options);

            if (selected == null) break;

            switch (selected) {
                case "view" -> viewUsers();
                case "block" -> updateUserStatus(true);
                case "unblock" -> unblockUser();
                case "back" -> running = false;
                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }

    private void viewUsers() {
        try {
            List<User> users = userManagementService.getAllUsers();

            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("REGISTERED USERS"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            if (users.isEmpty()) inputRenderer.printMsg("No users found.");
            else {
                inputRenderer.printMsg(String.format("%-6s %-30s %-12s %-12s", "ID", "EMAIL", "ROLE", "STATUS"));
                inputRenderer.printMsg(CLIDesign.DIVIDER);

                for (User user : users) {
                    inputRenderer.printMsg(String.format( "%-6d %-30s %-12s %-12s", user.getId(), user.getEmail(), user.getRole(), user.getStatus()));
                }
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("Total users: " + users.size());
            inputRenderer.printMsg(CLIDesign.BOTTOM);
        }
        catch (SQLException e) {
            inputRenderer.printMsg("Failed to retrieve users: " + e.getMessage());
        }
        catch (SecurityException e) {
            inputRenderer.printMsg(e.getMessage());
        }
    }

    private void updateUserStatus(boolean block) {
        try {
            Long userId = Long.parseLong(inputRenderer.readRequiredText("Enter User ID: "));

            userManagementService.blockUser(userId);
            inputRenderer.printMsg("User blocked successfully.");
        }
        catch (NumberFormatException e) {
            inputRenderer.printMsg("Invalid user ID. Please enter a numeric ID.");
        }
        catch (IllegalArgumentException | SecurityException e) {
            inputRenderer.printMsg(e.getMessage());
        }
        catch (SQLException e) {
            inputRenderer.printMsg("Database error: " + e.getMessage());
        }
    }

    private void unblockUser() {
        try {
            List<User> blockedUsers = userManagementService.getBlockedUsers();

            if (blockedUsers.isEmpty()) {
                inputRenderer.printMsg("");
                inputRenderer.printMsg("No blocked users found.");
                inputRenderer.printMsg("");
                return;
            }

            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("BLOCKED USERS"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg(String.format("%-6s %-30s %-12s %-12s", "ID", "EMAIL", "ROLE", "STATUS"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            for (User user : blockedUsers) {
                inputRenderer.printMsg(String.format("%-6d %-30s %-12s %-12s",user.getId(), user.getEmail(), user.getRole(), user.getStatus()));
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("Total blocked users: " + blockedUsers.size());
            inputRenderer.printMsg(CLIDesign.BOTTOM);

            Long userId = Long.parseLong(inputRenderer.readRequiredText("Enter User ID to unblock: "));

            boolean found = false;

            for (User user : blockedUsers) {
                if (user.getId().equals(userId)) {
                    found = true;
                    break;
                }
            }

            if (!found) {
                inputRenderer.printMsg("Invalid selection. Enter an ID from the blocked users list.");
                return;
            }

            userManagementService.unblockUser(userId);
            inputRenderer.printMsg("User unblocked successfully.");
        }
        catch (NumberFormatException e) {
            inputRenderer.printMsg("Invalid user ID. Please enter a numeric ID.");
        }
        catch (IllegalArgumentException | SecurityException e) {
            inputRenderer.printMsg(e.getMessage());
        }
        catch (SQLException e) {
            inputRenderer.printMsg("Database error: " + e.getMessage());
        }
    }
}
