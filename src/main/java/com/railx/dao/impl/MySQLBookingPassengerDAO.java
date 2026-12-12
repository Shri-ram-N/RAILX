package com.railx.dao.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import com.railx.dao.BookingPassengerDAO;
import com.railx.model.BookingPassenger;
import com.railx.model.enums.TravelClass;

public class MySQLBookingPassengerDAO implements BookingPassengerDAO{

    private static final String GET_MAX_QUEUE_POSITION = "select coalesce(max(bp.queue_position),0) as max_queue_position from booking_passengers bp join bookings b on b.id = bp.booking_id join train_stops src on src.id = b.source_stop_id join train_stops dest on dest.id = b.destination_stop_id where src.train_run_id = ? and b.travel_class = ? and src.stop_sequence = ? and dest.stop_sequence = ? and bp.reservation_status = 'WAITLISTED'";

    private static final String INSERT_BOOKING_PASSENGERS = "insert into booking_passengers (booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare) values (?, ?, ?, ?, ?, ?, ?, ?)";

    @Override
    public int getMaxQueuePosition(Connection connection, Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(GET_MAX_QUEUE_POSITION)) {
            ps.setLong(1, trainRunId);
            ps.setString(2, travelClass.name());
            ps.setInt(3, sourceSequence);
            ps.setInt(4, destinationSequence);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("max_queue_position");
                else throw new SQLException("Unable to retrieve maximum queue position");
                
            }
        }
    }

    @Override
    public int insertBookingPassengers(Connection connection, Long bookingId, List<BookingPassenger> bookingPassengers, BigDecimal passengerFare) throws SQLException {

        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");
        if (bookingPassengers == null || bookingPassengers.isEmpty()) throw new IllegalArgumentException("At least one passenger is required");
        if (passengerFare == null || passengerFare.signum() < 0) throw new IllegalArgumentException("Invalid passenger fare");

        try (PreparedStatement ps = connection.prepareStatement(INSERT_BOOKING_PASSENGERS)) {

            for (BookingPassenger passenger : bookingPassengers) {
                if (passenger == null) throw new IllegalArgumentException("Passenger cannot be null");
                if (passenger.getPassengerName() == null || passenger.getPassengerName().isBlank()) throw new IllegalArgumentException("Passenger name cannot be blank");
                if (passenger.getPassengerAge() == null || passenger.getPassengerAge() < 0) throw new IllegalArgumentException("Invalid passenger age");
                if (passenger.getPassengerGender() == null) throw new IllegalArgumentException("Passenger gender cannot be null");
                if (passenger.getReservationStatus() == null) throw new IllegalArgumentException("Reservation status cannot be null");

                ps.setLong(1, bookingId);

                if (passenger.getPassengerProfileId() == null) ps.setNull(2, java.sql.Types.BIGINT);
                else ps.setLong(2, passenger.getPassengerProfileId());

                ps.setString(3, passenger.getPassengerName());
                ps.setInt(4, passenger.getPassengerAge());
                ps.setString(5, passenger.getPassengerGender().name());
                ps.setString(6, passenger.getReservationStatus().name());

                if (passenger.getQueuePosition() == null) ps.setNull(7, java.sql.Types.INTEGER);
                else ps.setInt(7, passenger.getQueuePosition());

                ps.setBigDecimal(8, passengerFare);
                
                ps.addBatch();
            }

            int[] results = ps.executeBatch();
            int insertedCount = 0;
            for (int result : results) {
                if (result == Statement.EXECUTE_FAILED) throw new SQLException("Failed to insert booking passenger");
                insertedCount++;
            }
            return insertedCount;
        }
    }
}
