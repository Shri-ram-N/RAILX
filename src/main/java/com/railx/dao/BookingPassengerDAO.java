package com.railx.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.BookingPassenger;
import com.railx.model.enums.TravelClass;

public interface  BookingPassengerDAO {
    
    int getMaxQueuePosition(Connection connection,Long trainRunId,TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;

    int insertBookingPassengers(Connection connection, Long bookingId, List<BookingPassenger> bookingPassengers, BigDecimal passengerFare) throws SQLException;
}
