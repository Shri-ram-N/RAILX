package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.dto.SeatAvailabilityDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.Train;
import com.railx.model.enums.TrainStatus;
import com.railx.model.enums.TravelClass;

public interface TrainDAO {
    List<TrainSearchResponseDTO> searchTrains(Connection connection,TrainSearchRequestDTO request) throws SQLException;

    List<TrainRouteStopDTO> getTrainRoute(Connection connection, Long trainRunId) throws SQLException;

    TrainSearchResponseDTO getTrainRunDetails(Connection connection,Long trainRunId) throws SQLException;

    List<TravelClass> getAvailableClasses(Connection connection, Long trainRunId) throws SQLException;

    SeatAvailabilityDTO getSeatAvailability(Connection connection, Long trainRunId, TravelClass travelClass, int sourceSequence,int destinationSequence) throws SQLException;

    boolean validateJourneyStops(Connection connection,Long trainRunId,Long sourceStopId,Long destinationStopId) throws SQLException;

    Long createTrain(Connection connection, Train train) throws SQLException;

    int updateTrain(Connection connection, Train train) throws SQLException;

    Train findTrainById(Connection connection, Long trainId) throws SQLException;

    List<Train> findAllTrains(Connection connection) throws SQLException;

    int updateTrainStatus(Connection connection, Long trainId, TrainStatus status) throws SQLException;
}
