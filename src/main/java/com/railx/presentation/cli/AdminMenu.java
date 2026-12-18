package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import com.railx.model.Booking;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.auth.AuthService;
import com.railx.service.booking.BookingService;
import com.railx.service.station.StationService;
import com.railx.service.train.TrainRunService;
import com.railx.service.train.TrainService;
import com.railx.util.DashboardUtils;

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
    private final TrainService trainService;
    private final StationService stationService;
    private final TrainRunService trainRunService;
    private final BookingService bookingService;

    public AdminMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, AuthService authService,UserManagementMenu userManagementMenu, CoachBerthManagementMenu coachBerthManagementMenu,TrainManagementMenu trainManagementMenu, StationManagementMenu stationManagementMenu,TrainScheduleManagementMenu trainScheduleManagementMenu, BookingMonitoringMenu bookingMonitoringMenu,TrainService trainService, StationService stationService, TrainRunService trainRunService,BookingService bookingService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.authService = authService;
        this.userManagementMenu = userManagementMenu;
        this.coachBerthManagementMenu = coachBerthManagementMenu;
        this.trainManagementMenu = trainManagementMenu;
        this.stationManagementMenu = stationManagementMenu;
        this.trainScheduleManagementMenu = trainScheduleManagementMenu;
        this.bookingMonitoringMenu = bookingMonitoringMenu;
        this.trainService = trainService;
        this.stationService = stationService;
        this.trainRunService = trainRunService;
        this.bookingService = bookingService;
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
            displayDashboard();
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

    private void displayDashboard() {
        try {
            int totalTrains = trainService.getAllTrains().size();
            int totalStations = stationService.getAllStations().size();
            int totalRuns = trainRunService.getAllTrainRuns().size();

            List<Booking> bookings = bookingService.getAllBookings();

            int confirmed = 0;
            int pending = 0;
            int cancelled = 0;
            int expired = 0;
            int partial = 0;
            int successfulPayments = 0;
            int pendingPayments = 0;
            int failedPayments = 0;

            for (Booking booking : bookings) {
                if (booking.getBookingStatus() == BookingStatus.CONFIRMED) confirmed++;
                else if (booking.getBookingStatus() == BookingStatus.PENDING_PAYMENT) pending++;
                else if (booking.getBookingStatus() == BookingStatus.CANCELLED) cancelled++;
                else if (booking.getBookingStatus() == BookingStatus.EXPIRED) expired++;
                else if (booking.getBookingStatus() == BookingStatus.PARTIALLY_CANCELLED) partial++;

                if (booking.getPaymentStatus() == PaymentStatus.SUCCESS) successfulPayments++;
                else if (booking.getPaymentStatus() == PaymentStatus.PENDING) pendingPayments++;
                else if (booking.getPaymentStatus() == PaymentStatus.FAILED) failedPayments++;
            }

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("RAILX | ADMIN CONTROL CENTER"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  "+DashboardUtils.getCurrentDate()+ "                                    " + DashboardUtils.getCurrentTime()+" IST");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  SYSTEM OVERVIEW");
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg("");
            inputRenderer.printMsg("  +----------------------+  +----------------------+");
            inputRenderer.printMsg("  |    TOTAL TRAINS      |  |    TOTAL STATIONS    |");
            inputRenderer.printMsg(String.format("  |         %-12d |  |         %-12d |", totalTrains, totalStations));
            inputRenderer.printMsg("  +----------------------+  +----------------------+");

            inputRenderer.printMsg("");
            inputRenderer.printMsg("  +----------------------+  +----------------------+");
            inputRenderer.printMsg("  |     TRAIN RUNS       |  |    TOTAL BOOKINGS    |");
            inputRenderer.printMsg(String.format("  |         %-12d |  |         %-12d |", totalRuns, bookings.size()));
            inputRenderer.printMsg("  +----------------------+  +----------------------+");

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  BOOKING STATISTICS");
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg(String.format("  %-24s : %d", "Confirmed", confirmed));
            inputRenderer.printMsg(String.format("  %-24s : %d", "Pending Payment", pending));
            inputRenderer.printMsg(String.format("  %-24s : %d", "Partially Cancelled", partial));
            inputRenderer.printMsg(String.format("  %-24s : %d", "Cancelled", cancelled));
            inputRenderer.printMsg(String.format("  %-24s : %d", "Expired", expired));

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  PAYMENT OVERVIEW");
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg("");
            inputRenderer.printMsg("  +----------------------+  +----------------------+");
            inputRenderer.printMsg("  |   SUCCESSFUL         |  |     PENDING          |");
            inputRenderer.printMsg(String.format("  |         %-12d |  |         %-12d |", successfulPayments, pendingPayments));
            inputRenderer.printMsg("  +----------------------+  +----------------------+");

            inputRenderer.printMsg("");
            inputRenderer.printMsg("  +----------------------+");
            inputRenderer.printMsg("  |      FAILED          |");
            inputRenderer.printMsg(String.format("  |         %-12d |", failedPayments));
            inputRenderer.printMsg("  +----------------------+");

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  RAILX ADMINISTRATION | SYSTEM MONITORING");
            inputRenderer.printMsg(CLIDesign.BOTTOM);
            inputRenderer.printMsg("");

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to load admin dashboard: " + e.getMessage());
        }
    }

}
