package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;

import com.railx.model.enums.TravelClass;

public interface  BookingPassengerDAO {
    
    int getMaxQueuePosition(Connection connection,Long trainRunId,TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;
}
