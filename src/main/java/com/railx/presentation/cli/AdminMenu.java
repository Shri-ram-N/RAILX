package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.auth.AuthService;

public class AdminMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final AuthService authService;
    private final UserManagementMenu userManagementMenu;
    private final CoachBerthManagementMenu coachBerthManagementMenu;
    private final TrainManagementMenu trainManagementMenu;
    private final StationManagementMenu stationManagementMenu;
    private final TrainScheduleManagementMenu trainScheduleManagementMenu;
    private final BookingMonitoringMenu bookingMonitoringMenu;

    public AdminMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, AuthService authService,UserManagementMenu userManagementMenu, CoachBerthManagementMenu coachBerthManagementMenu,TrainManagementMenu trainManagementMenu, StationManagementMenu stationManagementMenu,TrainScheduleManagementMenu trainScheduleManagementMenu, BookingMonitoringMenu bookingMonitoringMenu) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.authService = authService;
        this.userManagementMenu = userManagementMenu;
        this.coachBerthManagementMenu = coachBerthManagementMenu;
        this.trainManagementMenu = trainManagementMenu;
        this.stationManagementMenu = stationManagementMenu;
        this.trainScheduleManagementMenu = trainScheduleManagementMenu;
        this.bookingMonitoringMenu = bookingMonitoringMenu;
    }

    public void show() throws IOException {
        boolean running = true;

        List<MenuOption> options = List.of(
                new MenuOption("trains", "Manage Trains"),
                new MenuOption("stations", "Manage Stations"),
                new MenuOption("schedules", "Manage Train Schedules"),
                new MenuOption("coaches", "Manage Coaches & Berths"),
                new MenuOption("bookings", "Monitor Bookings"),
                new MenuOption("users", "Manage Users"),
                new MenuOption("logout", "Logout")
        );

        while (running) {
            String selected = menuRenderer.showMenu("adminMenu", "ADMIN DASHBOARD", options);
            if (selected == null) break;

            switch (selected) {
                case "trains" -> trainManagementMenu.show();
                case "stations" -> stationManagementMenu.show();
                case "schedules" -> trainScheduleManagementMenu.show();
                case "coaches" -> coachBerthManagementMenu.show();
                case "bookings" -> bookingMonitoringMenu.show();
                case "users" -> userManagementMenu.show();
                case "logout" -> {
                    authService.logout();
                    inputRenderer.printMsg("Logged out successfully.");
                    running = false;
                }
                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }
}
