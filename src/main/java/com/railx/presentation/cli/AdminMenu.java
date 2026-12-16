package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.auth.AuthService;

public class AdminMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final AuthService authService;

    public AdminMenu(MenuRenderer menuRenderer,InputRenderer inputRenderer, AuthService authService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.authService = authService;
    }

    public void show() throws IOException {
        boolean running = true;
        List<MenuOption> options = List.of(
                new MenuOption("trains", "Manage Trains"),
                new MenuOption("stations", "Manage Stations"),
                new MenuOption("schedules", "Manage Train Schedules"),
                new MenuOption("coaches", "Manage Coaches"),
                new MenuOption("berths", "Manage Berths"),
                new MenuOption("bookings", "Monitor Bookings"),
                new MenuOption("logout", "Logout")
        );

        while (running) {
            String selected = menuRenderer.showMenu("adminMenu","ADMIN DASHBOARD",options);
            if (selected == null) break;
            switch (selected) {

                case "trains" -> inputRenderer.printMessage("Manage Trains selected.");

                case "stations" -> inputRenderer.printMessage("Manage Stations selected.");

                case "schedules" -> inputRenderer.printMessage("Manage Train Schedules selected.");

                case "coaches" -> inputRenderer.printMessage("Manage Coaches selected.");

                case "berths" -> inputRenderer.printMessage("Manage Berths selected.");

                case "bookings" -> inputRenderer.printMessage("Monitor Bookings selected.");

                case "logout" -> {
                    authService.logout();
                    inputRenderer.printMessage("Logged out successfully.");
                    running = false;
                }

                default -> inputRenderer.printMessage("Invalid selection.");
            }
        }
    }
}
