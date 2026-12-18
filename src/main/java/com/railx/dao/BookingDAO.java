package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.Booking;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;

public interface BookingDAO {
    Long createBooking(Connection connection, Booking booking) throws SQLException;

    int updateBookingStatus(Connection connection,Long bookingId,BookingStatus status) throws SQLException;

    Booking findById(Connection connection, Long bookingId) throws SQLException;

    int updatePaymentStatus(Connection connection, Long bookingId, PaymentStatus paymentStatus) throws SQLException;

    Booking findByIdForUpdate(Connection connection, Long bookingId) throws SQLException;

    List<Long> findExpiredBookingIds(Connection connection) throws SQLException;

    List<Booking> findBookingsByUserId(Connection connection, Long userId) throws SQLException;

    List<Booking> findAllBookings(Connection connection) throws SQLException;

    List<Booking> findBookingsByTrainId(Connection connection, Long trainId) throws SQLException;

    Booking findBookingByPnrAndUserId(Connection connection, String pnr, Long userId) throws SQLException;
}