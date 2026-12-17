package com.railx.dao.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.BookingPassengerDAO;
import com.railx.model.BookingPassenger;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.Gender;
import com.railx.model.enums.TravelClass;

public class MySQLBookingPassengerDAO implements BookingPassengerDAO{

    private static final String GET_MAX_QUEUE_POSITION = "select coalesce(max(bp.queue_position),0) as max_queue_position from booking_passengers bp join bookings b on b.id = bp.booking_id join train_stops src on src.id = b.source_stop_id join train_stops dest on dest.id = b.destination_stop_id where src.train_run_id = ? and b.travel_class = ? and src.stop_sequence = ? and dest.stop_sequence = ? and bp.reservation_status = 'WAITLISTED'";

    private static final String INSERT_BOOKING_PASSENGERS = "insert into booking_passengers (booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare) values (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String FIND_BY_ID = "select * from booking_passengers where id = ?";

    private static final String FIND_ACTIVE_PASSENGERS = "select * from booking_passengers where booking_id = ? and reservation_status != 'CANCELLED' order by id";

    private static final String FIND_FIRST_WAITLISTED_PASSENGER = """
            select bp.* from booking_passengers bp
            join bookings b on b.id = bp.booking_id
            join train_stops src on src.id = b.source_stop_id
            join train_stops dest on dest.id = b.destination_stop_id
            where src.train_run_id = ? and b.travel_class = ?
            and src.stop_sequence = ? and dest.stop_sequence = ?
            and bp.reservation_status = 'WAITLISTED'
            and b.booking_status IN ('CONFIRMED', 'PARTIALLY_CANCELLED')
            and b.payment_status = 'SUCCESS'
            order by bp.queue_position, bp.id limit 1""";

    private static final String FIND_FIRST_RAC_PASSENGER = """
            select bp.* from booking_passengers bp
            join bookings b on b.id = bp.booking_id
            join train_stops src on src.id = b.source_stop_id
            join train_stops dest on dest.id = b.destination_stop_id
            where src.train_run_id = ? and b.travel_class = ?
            and src.stop_sequence = ? and dest.stop_sequence = ?
            and bp.reservation_status = 'RAC'
            and b.booking_status IN ('CONFIRMED', 'PARTIALLY_CANCELLED')
            and b.payment_status = 'SUCCESS'
            order by bp.id limit 1""";

    private static final String UPDATE_RESERVATION_STATUS = "update booking_passengers set reservation_status = ?, queue_position = ? where id = ?";

    private static final String FIND_ALL_BY_BOOKING_ID = "select * from booking_passengers where booking_id = ? order by id";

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
    public List<BookingPassenger> insertBookingPassengers(Connection connection, Long bookingId,List<BookingPassenger> bookingPassengers, BigDecimal passengerFare) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");
        if (bookingPassengers == null || bookingPassengers.isEmpty()) throw new IllegalArgumentException("At least one passenger is required");
        if (passengerFare == null || passengerFare.signum() < 0) throw new IllegalArgumentException("Invalid passenger fare");

        List<BookingPassenger> insertedPassengers = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(INSERT_BOOKING_PASSENGERS, Statement.RETURN_GENERATED_KEYS)) {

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

                int rows = ps.executeUpdate();

                if (rows != 1) throw new SQLException("Failed to insert booking passenger");

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) passenger.setId(rs.getLong(1));
                    else throw new SQLException("Failed to retrieve booking passenger ID");
                }

                insertedPassengers.add(passenger);
            }
            return insertedPassengers;
        }
    }

    @Override
    public BookingPassenger findById(Connection connection, Long bookingPassengerId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingPassengerId == null || bookingPassengerId <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_BY_ID)) {
            ps.setLong(1, bookingPassengerId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapBookingPassenger(rs);
                return null;
            }
        }
    }

    @Override
    public List<BookingPassenger> findActivePassengers(Connection connection, Long bookingId) throws SQLException {

        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");

        List<BookingPassenger> passengers = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_ACTIVE_PASSENGERS)) {
            ps.setLong(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    passengers.add(mapBookingPassenger(rs));
                }
            }
        }

        return passengers;
    }

    @Override
    public BookingPassenger findFirstWaitlistedPassenger(Connection connection,Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");

        try (PreparedStatement ps = connection.prepareStatement(FIND_FIRST_WAITLISTED_PASSENGER)) {
            ps.setLong(1, trainRunId);
            ps.setString(2, travelClass.name());
            ps.setInt(3, sourceSequence);
            ps.setInt(4, destinationSequence);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapBookingPassenger(rs);
                return null;
            }
        }
    }

    @Override
    public BookingPassenger findFirstRacPassenger(Connection connection,Long trainRunId, TravelClass travelClass, int sourceSequence,int destinationSequence) throws SQLException {

        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");

        try (PreparedStatement ps = connection.prepareStatement(FIND_FIRST_RAC_PASSENGER)) {
            ps.setLong(1, trainRunId);
            ps.setString(2, travelClass.name());
            ps.setInt(3, sourceSequence);
            ps.setInt(4, destinationSequence);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapBookingPassenger(rs);
                return null;
            }
        }
    }

    @Override
    public int updateReservationStatus(Connection connection, Long bookingPassengerId, BookingPassengerStatus status, Integer queuePosition) throws SQLException {

        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingPassengerId == null || bookingPassengerId <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");
        if (status == null) throw new IllegalArgumentException("Reservation status cannot be null");

        if (status == BookingPassengerStatus.WAITLISTED) {
            if (queuePosition == null || queuePosition <= 0) throw new IllegalArgumentException("Waitlisted passenger must have a valid queue position");
        } 
        else if (queuePosition != null) throw new IllegalArgumentException("Only waitlisted passengers can have a queue position");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_RESERVATION_STATUS)) {
            ps.setString(1, status.name());

            if (queuePosition == null) ps.setNull(2, Types.INTEGER);
            else ps.setInt(2, queuePosition);

            ps.setLong(3, bookingPassengerId);

            return ps.executeUpdate();
        }
    }

    private BookingPassenger mapBookingPassenger(ResultSet rs) throws SQLException {
        BookingPassenger passenger = new BookingPassenger();

        passenger.setId(rs.getLong("id"));
        passenger.setBookingId(rs.getLong("booking_id"));
        long profileId = rs.getLong("passenger_profile_id");
        passenger.setPassengerProfileId(rs.wasNull() ? null : profileId);
        passenger.setPassengerName(rs.getString("passenger_name"));
        passenger.setPassengerAge(rs.getInt("passenger_age"));
        passenger.setPassengerGender(Gender.valueOf(rs.getString("passenger_gender")));
        passenger.setReservationStatus(BookingPassengerStatus.valueOf(rs.getString("reservation_status")));
        int queuePosition = rs.getInt("queue_position");
        passenger.setQueuePosition(rs.wasNull() ? null : queuePosition);
        passenger.setFare(rs.getBigDecimal("fare"));
        return passenger;
    }

    @Override
    public List<BookingPassenger> findAllByBookingId(Connection connection, Long bookingId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");

        List<BookingPassenger> passengers = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_BY_BOOKING_ID)) {
            ps.setLong(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    passengers.add(mapBookingPassenger(rs));
                }
            }
        }

        return passengers;
    }
}
