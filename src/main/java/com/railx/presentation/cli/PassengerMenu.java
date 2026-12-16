package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.auth.AuthService;

public class PassengerMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final AuthService authService;

    public PassengerMenu(MenuRenderer menuRenderer,InputRenderer inputRenderer,AuthService authService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.authService = authService;
    }

    public void show() throws IOException {
        boolean running = true;

        List<MenuOption> options = List.of(
                new MenuOption("search", "Search Trains"),
                new MenuOption("book", "Book Ticket"),
                new MenuOption("bookings", "My Bookings"),
                new MenuOption("cancel", "Cancel Booking"),
                new MenuOption("logout", "Logout")
        );

        while (running) {

            String selected = menuRenderer.showMenu("passengerMenu", "PASSENGER DASHBOARD",options); 
            if (selected == null) break;
            switch (selected) {
                case "search" -> inputRenderer.printMessage(
                        "Search Trains selected.");

                case "book" -> inputRenderer.printMessage(
                        "Book Ticket selected."
                );

                case "bookings" -> inputRenderer.printMessage(
                        "My Bookings selected."
                );

                case "cancel" -> inputRenderer.printMessage(
                        "Cancel Booking selected."
                );

                case "logout" -> {
                    authService.logout();
                    inputRenderer.printMessage("Logged out successfully.\n");
                    running = false;
                }

                default -> inputRenderer.printMessage("Invalid selection.");
            }
        }
    }
}
