package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import com.railx.model.Booking;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.booking.BookingService;

public class BookingMonitoringMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final BookingService bookingService;

    public BookingMonitoringMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, BookingService bookingService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.bookingService = bookingService;
    }

    public void show() throws IOException {
        List<MenuOption> options = List.of(
                new MenuOption("view", "View All Bookings"),
                new MenuOption("search", "Search Booking by ID"),
                new MenuOption("back", "Back")
        );

        boolean running = true;

        while (running) {
            String selected = menuRenderer.showMenu("bookingMonitoring", "BOOKING MONITORING", options);

            if (selected == null || selected.equals("back")) break;

            try {
                switch (selected) {
                    case "view" -> viewAllBookings();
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
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        if (bookings.isEmpty()) inputRenderer.printMsg("No bookings found.");
        else {
            for (Booking booking : bookings) {
                displayBooking(booking);
            }
        }

        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void searchBooking() {
        Long bookingId = readPositiveLong("Enter Booking ID: ");
        Booking booking = null;

        for (Booking item : bookingService.getAllBookings()) {
            if (item.getId().equals(bookingId)) {
                booking = item;
                break;
            }
        }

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
        inputRenderer.printMsg("Booking ID: " + booking.getId()+ " | PNR: " + booking.getPnr()+ " | User ID: " + booking.getUserId()+ " | Train Run ID: " + booking.getTrainRunId()+ " | Class: " + booking.getTravelClass()+ " | Booking Status: " + booking.getBookingStatus()+ " | Payment Status: " + booking.getPaymentStatus()+ " | Fare: " + booking.getTotalFare()+ " | Created: " + booking.getCreatedAt()
        );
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
}
