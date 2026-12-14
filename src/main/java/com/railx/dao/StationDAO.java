package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.Station;

public interface StationDAO {

    Long createStation(Connection connection, Station station) throws SQLException;

    int updateStation(Connection connection, Station station) throws SQLException;

    Station findStationById(Connection connection, Long stationId) throws SQLException;

    Station findStationByCode(Connection connection, String stationCode) throws SQLException;

    List<Station> findAllStations(Connection connection) throws SQLException;
}
