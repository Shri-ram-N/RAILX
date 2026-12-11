package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.railx.dao.BookingPassengerDAO;
import com.railx.model.enums.TravelClass;

public class MySQLBookingPassengerDAO implements BookingPassengerDAO{

    private static final String GET_MAX_QUEUE_POSITION = "select coalesce(max(bp.queue_position),0) as max_queue_position from booking_passengers bp join bookings b on b.id = bp.booking_id join train_stops src on src.id = b.source_stop_id join train_stops dest on dest.id = b.destination_stop_id where src.train_run_id = ? and b.travel_class = ? and src.stop_sequence = ? and dest.stop_sequence = ? and bp.reservation_status = 'WAITLISTED'";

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
    
}
