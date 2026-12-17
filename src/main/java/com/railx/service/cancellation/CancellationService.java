package com.railx.service.cancellation;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.SeatAllocationDAO;
import com.railx.database.JdbcTransactionManager;
import com.railx.model.Booking;
import com.railx.model.BookingPassenger;
import com.railx.model.SeatAllocation;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.service.auth.SessionManager;
import com.railx.service.reservation.ReservationPromotionService;

public class CancellationService {
    private static final Logger logger = LoggerFactory.getLogger(CancellationService.class);
    private final JdbcTransactionManager transactionManager;
    private final BookingDAO bookingDAO;
    private final BookingPassengerDAO bookingPassengerDAO;
    private final SeatAllocationDAO seatAllocationDAO;
    private final ReservationPromotionService promotionService;
    private final SessionManager sessionManager;

    public CancellationService(JdbcTransactionManager transactionManager, BookingDAO bookingDAO, BookingPassengerDAO bookingPassengerDAO, SeatAllocationDAO seatAllocationDAO, ReservationPromotionService promotionService, SessionManager sessionManager) {
        this.transactionManager = transactionManager;
        this.bookingDAO = bookingDAO;
        this.bookingPassengerDAO = bookingPassengerDAO;
        this.seatAllocationDAO = seatAllocationDAO;
        this.promotionService = promotionService;
        this.sessionManager = sessionManager;
    }

    public void cancelPassenger(Long bookingPassengerId) {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");
        if (bookingPassengerId == null || bookingPassengerId <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");

        try (Connection connection = transactionManager.begin()) {
            try {
                BookingPassenger passenger = bookingPassengerDAO.findById(connection, bookingPassengerId);
                if (passenger == null) throw new IllegalArgumentException("Passenger not found");

                Booking booking = bookingDAO.findById(connection, passenger.getBookingId());
                
                if (booking == null) throw new IllegalArgumentException("Booking not found");
                if (!booking.getUserId().equals(userId)) throw new SecurityException("You are not authorized to cancel this passenger");
                if (booking.getPaymentStatus() == PaymentStatus.PENDING) throw new IllegalStateException("Complete payment before cancelling passengers.");
                if (booking.getBookingStatus() == BookingStatus.CANCELLED || booking.getBookingStatus() == BookingStatus.EXPIRED) throw new IllegalStateException("This booking cannot be cancelled");

                BookingPassengerStatus reservationStatus = passenger.getReservationStatus();
                if (reservationStatus == BookingPassengerStatus.CANCELLED) throw new IllegalStateException("Passenger is already cancelled");

                SeatAllocation allocation = seatAllocationDAO.findActiveAllocation(connection, bookingPassengerId);
                if (reservationStatus != BookingPassengerStatus.WAITLISTED && allocation == null) throw new IllegalStateException("Active seat allocation not found");

                int updatedPassenger = bookingPassengerDAO.updateReservationStatus(connection, bookingPassengerId, BookingPassengerStatus.CANCELLED, null);
                if (updatedPassenger != 1) throw new SQLException("Failed to cancel passenger reservation");

                if (allocation != null) {
                    int cancelledAllocation = seatAllocationDAO.cancelActiveAllocation(connection, bookingPassengerId);
                    if (cancelledAllocation != 1) throw new SQLException("Failed to cancel seat allocation");
                }

                if (reservationStatus == BookingPassengerStatus.CONFIRMED) promotionService.promoteRacToConfirmed(connection, booking, allocation);
                else if (reservationStatus == BookingPassengerStatus.RAC) promotionService.promoteWaitlistedToRac(connection, booking, allocation);

                List<BookingPassenger> activePassengers = bookingPassengerDAO.findActivePassengers(connection, booking.getId());
                BookingStatus newBookingStatus;

                if (activePassengers.isEmpty()) newBookingStatus = BookingStatus.CANCELLED; 
                else newBookingStatus = BookingStatus.PARTIALLY_CANCELLED;

                int updatedBooking = bookingDAO.updateBookingStatus(connection, booking.getId(), newBookingStatus);
                if (updatedBooking != 1) throw new SQLException("Failed to update booking status");

                transactionManager.commit(connection);
                logger.info("Passenger {} cancelled successfully from booking {}", bookingPassengerId, booking.getId());

            } 
            catch (SQLException | RuntimeException e) {
                transactionManager.rollback(connection);
                logger.error("Failed to cancel passenger {}", bookingPassengerId, e);
                throw e;
            }
        } 
        catch (SQLException e) {
            logger.error("Database error while cancelling passenger {}", bookingPassengerId, e);
            throw new RuntimeException("Passenger cancellation failed", e);
        }
    }
}
