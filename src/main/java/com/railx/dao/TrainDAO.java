package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.enums.TravelClass;

public interface TrainDAO {
    List<TrainSearchResponseDTO> searchTrains(Connection connection,TrainSearchRequestDTO request) throws SQLException;

    List<TrainRouteStopDTO> getTrainRoute(Connection connection, Long trainRunId) throws SQLException;

    TrainSearchResponseDTO getTrainRunDetails(Connection connection,Long trainRunId) throws SQLException;

    List<TravelClass> getAvailableClasses(Connection connection, Long trainRunId) throws SQLException;
}
