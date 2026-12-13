package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import com.railx.model.Berth;
import com.railx.model.enums.TravelClass;

public interface SeatAllocationDAO {
    List<Berth> findAvailableConfirmedBerths(Connection connection, Long trainRunId, TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;

    Map<Long, List<Integer>> findAvailableRacPositions(Connection connection, Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) throws SQLException;
}
