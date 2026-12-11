package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.railx.dao.BookingDAO;
import com.railx.model.Booking;

public class MySQLBookingDAO implements BookingDAO{

    private static final String CREATE_BOOKING = "insert into bookings (pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, total_fare) values (?, ?, ?, ?, ?, ? ,?)"; 

    @Override
    public Long createBooking(Connection connection, Booking booking) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(CREATE_BOOKING, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, booking.getPnr());
            ps.setLong(2, booking.getUserId());
            ps.setLong(3, booking.getTrainRunId());
            ps.setLong(4, booking.getSourceStopId());
            ps.setLong(5, booking.getDestinationStopId());
            ps.setString(6, booking.getTravelClass().name());
            ps.setBigDecimal(7, booking.getTotalFare());

            int rows = ps.executeUpdate();

            if (rows != 1) throw new SQLException("Booking creation failed.");

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
                else throw new SQLException("Failed to create Booking.");
            }
        }
    }
}
