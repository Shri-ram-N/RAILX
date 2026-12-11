package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;

import com.railx.model.Booking;

public interface BookingDAO {
    Long createBooking(Connection connection, Booking booking) throws SQLException;
}