package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.StationDAO;
import com.railx.model.Station;
import com.railx.model.enums.StationStatus;

public class MySQLStationDAO implements StationDAO {

    private static final String CREATE_STATION_SQL = "insert into stations (station_code, station_name, city) values (?, ?, ?)";

    private static final String UPDATE_STATION_SQL = "update stations set station_code = ?, station_name = ?, city = ? where station_id = ?";

    private static final String FIND_STATION_BY_ID_SQL = "select station_id, station_code, station_name, city, status from stations where station_id = ?";

    private static final String FIND_STATION_BY_CODE_SQL = "select station_id, station_code, station_name, city, status from stations where station_code = ?";

    private static final String FIND_ALL_STATIONS_SQL = "select station_id, station_code, station_name, city, status from stations order by station_id";

    @Override
    public Long createStation(Connection connection, Station station) throws SQLException {
        if (station == null || station.getStationCode() == null || station.getStationCode().isBlank() || station.getStationName() == null || station.getStationName().isBlank() || station.getCity() == null || station.getCity().isBlank()) throw new IllegalArgumentException("Valid station details are required.");

        try (PreparedStatement ps = connection.prepareStatement(CREATE_STATION_SQL, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, station.getStationCode().trim().toUpperCase());
            ps.setString(2, station.getStationName().trim());
            ps.setString(3, station.getCity().trim());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }

        throw new SQLException("Station creation failed. Generated ID was not returned.");
    }

    @Override
    public int updateStation(Connection connection, Station station) throws SQLException {
        if (station == null || station.getStationId() == null || station.getStationCode() == null || station.getStationCode().isBlank() || station.getStationName() == null || station.getStationName().isBlank() || station.getCity() == null || station.getCity().isBlank()) throw new IllegalArgumentException("Valid station details are required.");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_STATION_SQL)) {
            ps.setString(1, station.getStationCode().trim().toUpperCase());
            ps.setString(2, station.getStationName().trim());
            ps.setString(3, station.getCity().trim());
            ps.setLong(4, station.getStationId());
            return ps.executeUpdate();
        }
    }

    @Override
    public Station findStationById(Connection connection, Long stationId) throws SQLException {
        if (stationId == null || stationId <= 0) throw new IllegalArgumentException("Valid station ID is required.");

        try (PreparedStatement ps = connection.prepareStatement(FIND_STATION_BY_ID_SQL)) {
            ps.setLong(1, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapStation(rs);
            }
        }
        return null;
    }

    @Override
    public Station findStationByCode(Connection connection, String stationCode) throws SQLException {
        if (stationCode == null || stationCode.isBlank()) throw new IllegalArgumentException("Station code is required.");

        try (PreparedStatement ps = connection.prepareStatement(FIND_STATION_BY_CODE_SQL)) {
            ps.setString(1, stationCode.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapStation(rs);
            }
        }
        return null;
    }

    @Override
    public List<Station> findAllStations(Connection connection) throws SQLException {
        List<Station> stations = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_STATIONS_SQL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stations.add(mapStation(rs));
            }
        }
        return stations;
    }

    private Station mapStation(ResultSet resultSet) throws SQLException {
        return new Station(resultSet.getLong("station_id"),resultSet.getString("station_code"),resultSet.getString("station_name"),resultSet.getString("city"),StationStatus.valueOf(resultSet.getString("status")));
    }
}
