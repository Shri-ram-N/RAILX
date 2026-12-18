package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import com.railx.dto.SeatAllocationResponseDTO;
import com.railx.model.Berth;
import com.railx.model.SeatAllocation;
import com.railx.model.enums.AllocationType;
import com.railx.model.enums.TravelClass;

public interface SeatAllocationDAO {
    List<Berth> findAvailableConfirmedBerths(Connection connection, Long trainRunId, TravelClass travelClass,int sourceSequence,int destinationSequence) throws SQLException;

    Map<Long, List<Integer>> findAvailableRacPositions(Connection connection, Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) throws SQLException;

    int insertSeatAllocations(Connection connection, List<SeatAllocation> allocations) throws SQLException;

    SeatAllocation findActiveAllocation(Connection connection,Long bookingPassengerId) throws SQLException;

    int cancelActiveAllocation(Connection connection,Long bookingPassengerId) throws SQLException;

    int updateAllocation(Connection connection, Long allocationId,Long berthId, AllocationType allocationType,Integer racPosition) throws SQLException;

    int cancelActiveAllocationsForBooking(Connection connection, Long bookingId) throws SQLException;

    SeatAllocationResponseDTO findActiveAllocationDetails(Connection connection, Long bookingPassengerId) throws SQLException;
}
