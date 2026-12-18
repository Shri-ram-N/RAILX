package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import com.railx.model.Booking;
import com.railx.model.Train;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.booking.BookingService;
import com.railx.service.train.TrainService;

public class BookingMonitoringMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final BookingService bookingService;
    private final TrainService trainService;

    public BookingMonitoringMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, BookingService bookingService, TrainService trainService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.bookingService = bookingService;
        this.trainService = trainService;
    }

    public void show() throws IOException {
        List<MenuOption> options = List.of(
                new MenuOption("view", "View All Bookings"),
                new MenuOption("train", "View Bookings by Train"),
                new MenuOption("search", "Search Booking by ID"),
                new MenuOption("back", "Back")
        );

        while (true) {
            String selected = menuRenderer.showMenu("bookingMonitoring", "BOOKING MONITORING", options);

            if (selected == null || selected.equals("back")) break;

            try {
                switch (selected) {
                    case "view" -> viewAllBookings();
                    case "train" -> viewBookingsByTrain();
                    case "search" -> searchBooking();
                    default -> inputRenderer.printMsg("Invalid selection.");
                }
            }
            catch (RuntimeException e) {
                inputRenderer.printMsg("Error: " + e.getMessage());
            }
        }
    }

    private void viewAllBookings() {
        List<Booking> bookings = bookingService.getAllBookings();

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("ALL BOOKINGS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER+ "─────");

        displayBookingTable(bookings);

        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg("Total Bookings: " + bookings.size());
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void searchBooking() {
        viewAllBookings();

        Long bookingId = readPositiveLong("Enter Booking ID ");
        Booking booking = bookingService.getBookingById(bookingId);

        if (booking == null) {
            inputRenderer.printMsg("Booking not found.");
            return;
        }

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("BOOKING DETAILS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        displayBooking(booking);

        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void displayBooking(Booking booking) {
        inputRenderer.printMsg("Booking ID: " + booking.getId()+ " | PNR: " + booking.getPnr()+ " | User ID: " + booking.getUserId()+ " | Train Run ID: " + booking.getTrainRunId()+ " | Class: " + booking.getTravelClass()+ " | Booking Status: " + booking.getBookingStatus()+ " | Payment Status: " + booking.getPaymentStatus()+ " | Fare: " + booking.getTotalFare()+ " | Created: " + booking.getCreatedAt().toString().replace("T", " "));
    }

    private Long readPositiveLong(String message) {
        while (true) {
            try {
                long value = Long.parseLong(inputRenderer.readRequiredText(message));
                if (value <= 0) {
                    inputRenderer.printMsg("Value must be greater than zero.");
                    continue;
                }
                return value;
            }
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Invalid input. Enter a valid number.");
            }
        }
    }

    private void displayBookingTable(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            inputRenderer.printMsg("No bookings found.");
            return;
        }

        inputRenderer.printMsg(String.format("%-6s %-14s %-9s %-10s %-12s %-20s %-12s","ID", "PNR", "USER ID", "RUN ID", "CLASS", "BOOKING", "PAYMENT"));
        inputRenderer.printMsg(CLIDesign.DIVIDER+ "─────");

        for (Booking booking : bookings) {
            inputRenderer.printMsg(String.format("%-6s %-14s %-9s %-10s %-12s %-20s %-12s",booking.getId(),booking.getPnr(),booking.getUserId(),booking.getTrainRunId(),booking.getTravelClass().name().replace("_", " "),booking.getBookingStatus(),booking.getPaymentStatus()));
        }
    }

    private void viewBookingsByTrain() {
        List<Train> trains = trainService.getAllTrains();

        if (trains.isEmpty()) {
            inputRenderer.printMsg("No trains found.");
            return;
        }

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("SELECT TRAIN"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg(String.format("%-8s %-15s %-30s %-15s", "ID", "NUMBER", "TRAIN NAME", "STATUS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        for (Train train : trains) {
            inputRenderer.printMsg(String.format("%-8d %-15s %-30s %-15s", train.getId(), train.getTrainNumber(), train.getTrainName(), train.getStatus()));
        }

        inputRenderer.printMsg(CLIDesign.DIVIDER);

        Long trainId = readPositiveLong("Select Train ID: ");
        Train selectedTrain = null;

        for (Train train : trains) {
            if (train.getId().equals(trainId)) {
                selectedTrain = train;
                break;
            }
        }

        if (selectedTrain == null) {
            inputRenderer.printMsg("Invalid Train ID.");
            return;
        }

        List<Booking> bookings = bookingService.getBookingsByTrainId(trainId);

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("BOOKINGS - " + selectedTrain.getTrainName()));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        displayBookingTable(bookings);
        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg("Total Bookings: " + bookings.size());
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }
}
