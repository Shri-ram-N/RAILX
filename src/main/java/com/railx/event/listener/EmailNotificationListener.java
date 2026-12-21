package com.railx.event.listener;

import java.sql.Connection;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.UserDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.event.ApplicationEventListener;
import com.railx.event.booking.BookingCreatedEvent;
import com.railx.model.Booking;
import com.railx.model.BookingPassenger;
import com.railx.model.User;
import com.railx.service.email.EmailService;

public class EmailNotificationListener implements ApplicationEventListener<BookingCreatedEvent> {
    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationListener.class);
    private final DatabaseConnectionManager connectionManager;
    private final BookingDAO bookingDAO;
    private final BookingPassengerDAO bookingPassengerDAO;
    private final UserDAO userDAO;
    private final EmailService emailService;

    public EmailNotificationListener(DatabaseConnectionManager connectionManager, BookingDAO bookingDAO, BookingPassengerDAO bookingPassengerDAO, UserDAO userDAO, EmailService emailService) {
        this.connectionManager = connectionManager;
        this.bookingDAO = bookingDAO;
        this.bookingPassengerDAO = bookingPassengerDAO;
        this.userDAO = userDAO;
        this.emailService = emailService;
    }

    @Override
    public void onEvent(BookingCreatedEvent event) {
        try (Connection connection = connectionManager.getConnection()) {

            Booking booking = bookingDAO.findById(connection, event.getBookingId());

            if (booking == null) {
                logger.warn("Booking not found. Booking ID: {}", event.getBookingId());
                return;
            }

            User user = userDAO.findUserById(connection, event.getUserId());

            if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
                logger.warn("User email unavailable. User ID: {}", event.getUserId());
                return;
            }

            List<BookingPassenger> passengers = bookingPassengerDAO.findAllByBookingId(connection, event.getBookingId());

            StringBuilder passengerDetails = new StringBuilder();

            for (int i=0;i<passengers.size();i++) {
                BookingPassenger passenger = passengers.get(i);
                passengerDetails.append("%d. %s | Age: %d | Status: %s".formatted(i+1, passenger.getPassengerName(),passenger.getPassengerAge(),passenger.getReservationStatus()
                ));
                if (passenger.getQueuePosition() != null) passengerDetails.append(" | Queue Position: ").append(passenger.getQueuePosition());
                passengerDetails.append("\n");
            }

            String body = """
                    Hello,

                    Your booking has been created successfully.

                    BOOKING DETAILS
                    ----------------------------------------
                    PNR: %s
                    Booking ID: %s
                    Travel Class: %s
                    Total Fare: Rs. %s
                    Booking Status: %s
                    Payment Status: %s

                    PASSENGER DETAILS
                    ----------------------------------------
                    %s

                    IMPORTANT
                    ----------------------------------------
                    Your booking is awaiting payment.
                    Please complete the payment before the deadline.
                    Your ticket will not be confirmed until payment succeeds.

                    Thank you for choosing RAILX.
                    Have a safe journey!

                    RAILX Support Team
                    """.formatted(
                    booking.getPnr(),
                    booking.getId(),
                    booking.getTravelClass(),
                    booking.getTotalFare(),
                    booking.getBookingStatus(),
                    booking.getPaymentStatus(),
                    passengerDetails
            );

            emailService.sendEmail(user.getEmail(), "RAILX Booking Created - PNR " + booking.getPnr(), body);

            logger.info("Booking email sent successfully. PNR: {}, User ID: {}", booking.getPnr(), event.getUserId());
        }
        catch (Exception e) {
            logger.error("Failed to send booking email. Booking ID: {}", event.getBookingId(), e);
        }
    }
}
