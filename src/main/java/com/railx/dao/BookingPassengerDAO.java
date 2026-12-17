package com.railx.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.BookingPassenger;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.TravelClass;

public interface  BookingPassengerDAO {
    
    int getMaxQueuePosition(Connection connection,Long trainRunId,TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;

    List<BookingPassenger> insertBookingPassengers(Connection connection, Long bookingId, List<BookingPassenger> bookingPassengers, BigDecimal passengerFare) throws SQLException;

    BookingPassenger findById(Connection connection, Long bookingPassengerId) throws SQLException;

    List<BookingPassenger> findActivePassengers(Connection connection, Long bookingId) throws SQLException;

    BookingPassenger findFirstWaitlistedPassenger(Connection connection,Long trainRunId,TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;

    BookingPassenger findFirstRacPassenger(Connection connection,Long trainRunId,TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;

    int updateReservationStatus(Connection connection,Long bookingPassengerId,BookingPassengerStatus status,Integer queuePosition) throws SQLException;

    List<BookingPassenger> findAllByBookingId(Connection connection, Long bookingId) throws SQLException;
}
