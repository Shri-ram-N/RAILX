package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;

public interface TrainSearchDAO {
    List<TrainSearchResponseDTO> searchTrains(Connection connection,TrainSearchRequestDTO request) throws SQLException;
}
