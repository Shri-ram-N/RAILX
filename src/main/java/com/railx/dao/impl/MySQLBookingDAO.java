package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.BookingDAO;
import com.railx.model.Booking;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.model.enums.TravelClass;

public class MySQLBookingDAO implements BookingDAO{

    private static final String CREATE_BOOKING = "insert into bookings (pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, total_fare, payment_deadline) values (?, ?, ?, ?, ?, ? ,?, ?)"; 

    private static final String UPDATE_BOOKING_STATUS = "update bookings set booking_status = ? where id = ?";

    private static final String FIND_BOOKING_BY_ID = "select * from bookings where id = ?";

    private static final String UPDATE_BOOKING_PAYMENT_STATUS = "update bookings set payment_status = ? where id = ?";

    private static final String FIND_BOOKING_BY_ID_FOR_UPDATE = "select * from bookings where id = ? for update";

    private static final String FIND_EXPIRED_BOOKING_IDS = "select id from bookings where booking_status = 'PENDING_PAYMENT' and payment_deadline is not null and payment_deadline <= current_timestamp order by payment_deadline, id limit 100";

    private static final String FIND_BOOKINGS_BY_USER_ID = "select * from bookings where user_id = ? order by created_at desc";

    private static final String FIND_ALL_BOOKINGS = "select * from bookings";

    private static final String FIND_BOOKINGS_BY_TRAIN_ID = "select b.* from bookings b join train_runs tr on b.train_run_id = tr.train_run_id where tr.train_id = ? order by b.created_at desc";

    private static final String FIND_BOOKING_BY_PNR_AND_USER_ID = "select * from bookings where pnr = ? and user_id = ?";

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
            ps.setTimestamp(8, Timestamp.valueOf(booking.getPaymentDeadline()));

            int rows = ps.executeUpdate();

            if (rows != 1) throw new SQLException("Booking creation failed.");

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
                else throw new SQLException("Failed to create Booking.");
            }
        }
    }

    @Override
    public int updateBookingStatus(Connection connection, Long bookingId,BookingStatus bookingStatus) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");
        if (bookingStatus == null) throw new IllegalArgumentException("Booking status cannot be null");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_BOOKING_STATUS)) {
            ps.setString(1, bookingStatus.name());
            ps.setLong(2, bookingId);

            return ps.executeUpdate();
        }
    }

    @Override
    public Booking findById(Connection connection, Long bookingId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_BOOKING_BY_ID)) {
            ps.setLong(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Booking booking = new Booking();

                    booking.setId(rs.getLong("id"));
                    booking.setPnr(rs.getString("pnr"));
                    booking.setUserId(rs.getLong("user_id"));
                    booking.setTrainRunId(rs.getLong("train_run_id"));
                    booking.setSourceStopId(rs.getLong("source_stop_id"));
                    booking.setDestinationStopId(rs.getLong("destination_stop_id"));
                    booking.setTravelClass(TravelClass.valueOf(rs.getString("travel_class")));
                    booking.setBookingStatus(BookingStatus.valueOf(rs.getString("booking_status")));
                    booking.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
                    booking.setTotalFare(rs.getBigDecimal("total_fare"));
                    booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    Timestamp deadline = rs.getTimestamp("payment_deadline");
                    booking.setPaymentDeadline(deadline != null ? deadline.toLocalDateTime() : null);
                    return booking;
                }

                return null;
            }
        }
    }

    @Override
    public int updatePaymentStatus(Connection connection, Long bookingId,PaymentStatus paymentStatus) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");
        if (paymentStatus == null) throw new IllegalArgumentException("Payment status cannot be null");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_BOOKING_PAYMENT_STATUS)) {
            ps.setString(1, paymentStatus.name());
            ps.setLong(2, bookingId);
            return ps.executeUpdate();
        }
    }

    @Override
    public Booking findByIdForUpdate(Connection connection, Long bookingId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_BOOKING_BY_ID_FOR_UPDATE)) {
            ps.setLong(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Booking booking = new Booking();
                    booking.setId(rs.getLong("id"));
                    booking.setPnr(rs.getString("pnr"));
                    booking.setUserId(rs.getLong("user_id"));
                    booking.setTrainRunId(rs.getLong("train_run_id"));
                    booking.setSourceStopId(rs.getLong("source_stop_id"));
                    booking.setDestinationStopId(rs.getLong("destination_stop_id"));
                    booking.setTravelClass(TravelClass.valueOf(rs.getString("travel_class")));
                    booking.setBookingStatus(BookingStatus.valueOf(rs.getString("booking_status")));
                    booking.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
                    booking.setTotalFare(rs.getBigDecimal("total_fare"));
                    booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    Timestamp deadline = rs.getTimestamp("payment_deadline");
                    booking.setPaymentDeadline(deadline != null ? deadline.toLocalDateTime() : null);
                    return booking;
                }
            }
        }
        return null;
    }

    @Override
    public List<Long> findExpiredBookingIds(Connection connection) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");

        List<Long> expiredBookingIds = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(FIND_EXPIRED_BOOKING_IDS);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                expiredBookingIds.add(rs.getLong("id"));
            }
        }
        return expiredBookingIds;
    }

    @Override
    public List<Booking> findBookingsByUserId(Connection connection, Long userId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (userId == null || userId <= 0) throw new IllegalArgumentException("Invalid user ID");

        List<Booking> bookings = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_BOOKINGS_BY_USER_ID)) {
            ps.setLong(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Booking booking = new Booking();

                    booking.setId(rs.getLong("id"));
                    booking.setPnr(rs.getString("pnr"));
                    booking.setUserId(rs.getLong("user_id"));
                    booking.setTrainRunId(rs.getLong("train_run_id"));
                    booking.setSourceStopId(rs.getLong("source_stop_id"));
                    booking.setDestinationStopId(rs.getLong("destination_stop_id"));
                    booking.setTravelClass(TravelClass.valueOf(rs.getString("travel_class")));
                    booking.setBookingStatus(BookingStatus.valueOf(rs.getString("booking_status")));
                    booking.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
                    booking.setTotalFare(rs.getBigDecimal("total_fare"));
                    booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());

                    Timestamp deadline = rs.getTimestamp("payment_deadline");
                    booking.setPaymentDeadline(deadline != null ? deadline.toLocalDateTime() : null);

                    bookings.add(booking);
                }
            }
        }

        return bookings;
    }

    @Override
    public List<Booking> findAllBookings(Connection connection) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");

        List<Booking> bookings = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_BOOKINGS);
            ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Booking booking = new Booking();

                booking.setId(rs.getLong("id"));
                booking.setPnr(rs.getString("pnr"));
                booking.setUserId(rs.getLong("user_id"));
                booking.setTrainRunId(rs.getLong("train_run_id"));
                booking.setSourceStopId(rs.getLong("source_stop_id"));
                booking.setDestinationStopId(rs.getLong("destination_stop_id"));
                booking.setTravelClass(TravelClass.valueOf(rs.getString("travel_class")));
                booking.setBookingStatus(BookingStatus.valueOf(rs.getString("booking_status")));
                booking.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
                booking.setTotalFare(rs.getBigDecimal("total_fare"));
                booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());

                Timestamp deadline = rs.getTimestamp("payment_deadline");
                booking.setPaymentDeadline(deadline != null ? deadline.toLocalDateTime() : null);

                bookings.add(booking);
            }
        }

        return bookings;
    }

    @Override
    public List<Booking> findBookingsByTrainId(Connection connection, Long trainId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");

        List<Booking> bookings = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_BOOKINGS_BY_TRAIN_ID)) {
            ps.setLong(1, trainId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Booking booking = new Booking();

                    booking.setId(rs.getLong("id"));
                    booking.setPnr(rs.getString("pnr"));
                    booking.setUserId(rs.getLong("user_id"));
                    booking.setTrainRunId(rs.getLong("train_run_id"));
                    booking.setSourceStopId(rs.getLong("source_stop_id"));
                    booking.setDestinationStopId(rs.getLong("destination_stop_id"));
                    booking.setTravelClass(TravelClass.valueOf(rs.getString("travel_class")));
                    booking.setBookingStatus(BookingStatus.valueOf(rs.getString("booking_status")));
                    booking.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
                    booking.setTotalFare(rs.getBigDecimal("total_fare"));
                    booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());

                    Timestamp deadline = rs.getTimestamp("payment_deadline");
                    booking.setPaymentDeadline(deadline != null ? deadline.toLocalDateTime() : null);

                    bookings.add(booking);
                }
            }
        }

        return bookings;
    }

    @Override
    public Booking findBookingByPnrAndUserId(Connection connection, String pnr, Long userId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(FIND_BOOKING_BY_PNR_AND_USER_ID)) {
            ps.setString(1, pnr);
            ps.setLong(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Booking booking = new Booking();

                    booking.setId(rs.getLong("id"));
                    booking.setPnr(rs.getString("pnr"));
                    booking.setUserId(rs.getLong("user_id"));
                    booking.setTrainRunId(rs.getLong("train_run_id"));
                    booking.setSourceStopId(rs.getLong("source_stop_id"));
                    booking.setDestinationStopId(rs.getLong("destination_stop_id"));
                    booking.setTravelClass(TravelClass.valueOf(rs.getString("travel_class")));
                    booking.setBookingStatus(BookingStatus.valueOf(rs.getString("booking_status")));
                    booking.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
                    booking.setTotalFare(rs.getBigDecimal("total_fare"));
                    booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());

                    Timestamp deadline = rs.getTimestamp("payment_deadline");
                    booking.setPaymentDeadline(deadline != null ? deadline.toLocalDateTime() : null);

                    return booking;
                }
            }
        }
        return null;
    }
}
