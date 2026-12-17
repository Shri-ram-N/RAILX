package com.railx.service.booking;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.SeatAllocationDAO;
import com.railx.database.TransactionManager;
import com.railx.model.Booking;
import com.railx.model.BookingPassenger;
import com.railx.model.SeatAllocation;
import com.railx.model.enums.AllocationType;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.BookingStatus;
import com.railx.service.reservation.ReservationPromotionService;

public class BookingExpiryService {
    private static final Logger logger = LoggerFactory.getLogger(BookingExpiryService.class);
    private final TransactionManager transactionManager;
    private final BookingDAO bookingDAO;
    private final BookingPassengerDAO bookingPassengerDAO;
    private final SeatAllocationDAO seatAllocationDAO;
    private final ReservationPromotionService promotionService;

    public BookingExpiryService(TransactionManager transactionManager, BookingDAO bookingDAO, BookingPassengerDAO bookingPassengerDAO, SeatAllocationDAO seatAllocationDAO, ReservationPromotionService promotionService) {
        this.transactionManager = transactionManager;
        this.bookingDAO = bookingDAO;
        this.bookingPassengerDAO = bookingPassengerDAO;
        this.seatAllocationDAO = seatAllocationDAO;
        this.promotionService = promotionService;
    }

    public void expirePendingBookings() throws SQLException {
        int expiredCount = 0;
        Connection connection = null;

        try {
            connection = transactionManager.begin();

            List<Long> expiredBookingIds = bookingDAO.findExpiredBookingIds(connection);

            for (Long bookingId : expiredBookingIds) {
                Booking booking = bookingDAO.findByIdForUpdate(connection, bookingId);

                if (booking == null) continue;
                if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) continue;

                LocalDateTime deadline = booking.getPaymentDeadline();
                if (deadline == null || LocalDateTime.now().isBefore(deadline)) continue;

                int updated = bookingDAO.updateBookingStatus(connection, bookingId, BookingStatus.EXPIRED);
                if (updated != 1) throw new SQLException("Failed to expire booking: " + bookingId);

                List<BookingPassenger> passengers = bookingPassengerDAO.findActivePassengers(connection, bookingId);

                for (BookingPassenger passenger : passengers) {
                    if (passenger.getReservationStatus() != BookingPassengerStatus.CONFIRMED) continue;

                    SeatAllocation allocation = seatAllocationDAO.findActiveAllocation(connection, passenger.getId());

                    if (allocation == null) throw new SQLException("Active allocation not found for passenger: " + passenger.getId());
                    if (allocation.getAllocationType() != AllocationType.CONFIRMED) throw new SQLException("Invalid allocation type for confirmed passenger: " + passenger.getId());

                    int cancelled = seatAllocationDAO.cancelActiveAllocation(connection, passenger.getId());
                    if (cancelled != 1) throw new SQLException("Failed to release allocation for passenger: " + passenger.getId());

                    int passengerUpdated = bookingPassengerDAO.updateReservationStatus(connection, passenger.getId(), BookingPassengerStatus.CANCELLED, null);
                    if (passengerUpdated != 1) throw new SQLException("Failed to cancel passenger status: " + passenger.getId());

                    promotionService.promoteRacToConfirmed(connection, booking, allocation);
                }

                for (BookingPassenger passenger : passengers) {
                    if (passenger.getReservationStatus() != BookingPassengerStatus.RAC) continue;

                    SeatAllocation allocation = seatAllocationDAO.findActiveAllocation(connection, passenger.getId());

                    if (allocation == null) throw new SQLException("Active allocation not found for RAC passenger: " + passenger.getId());
                    if (allocation.getAllocationType() != AllocationType.RAC) throw new SQLException("Invalid allocation type for RAC passenger: " + passenger.getId());

                    int cancelled = seatAllocationDAO.cancelActiveAllocation(connection, passenger.getId());
                    if (cancelled != 1) throw new SQLException("Failed to release RAC allocation for passenger: " + passenger.getId());

                    int passengerUpdated = bookingPassengerDAO.updateReservationStatus(connection, passenger.getId(), BookingPassengerStatus.CANCELLED, null);
                    if (passengerUpdated != 1) throw new SQLException("Failed to cancel RAC passenger status: " + passenger.getId());

                    promotionService.promoteWaitlistedToRac(connection, booking, allocation);
                }

                for (BookingPassenger passenger : passengers) {
                    if (passenger.getReservationStatus() != BookingPassengerStatus.WAITLISTED) continue;

                    int passengerUpdated = bookingPassengerDAO.updateReservationStatus(connection, passenger.getId(), BookingPassengerStatus.CANCELLED, null);
                    if (passengerUpdated != 1) throw new SQLException("Failed to cancel waitlisted passenger: " + passenger.getId());
                }

                expiredCount++;
            }
            transactionManager.commit(connection);
            if (expiredCount > 0) logger.info("Successfully expired {} bookings.", expiredCount);
        }
        catch (SQLException | RuntimeException e) {
            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }
            logger.error("Booking expiry process failed", e);
            throw e;

        }
        finally {
            if (connection != null) {
                try {
                    connection.close();
                }
                catch (SQLException e) {
                    logger.warn("Failed to close database connection", e);
                }
            }
        }
    }
}
