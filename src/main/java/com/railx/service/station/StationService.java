package com.railx.service.station;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.StationDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.model.Station;
import com.railx.service.auth.SessionManager;

public class StationService {
    private static final Logger logger = LoggerFactory.getLogger(StationService.class);
    private final DatabaseConnectionManager databaseConnectionManager;
    private final StationDAO stationDAO;
    private final SessionManager sessionManager;

    public StationService(DatabaseConnectionManager databaseConnectionManager, StationDAO stationDAO, SessionManager sessionManager) {
        this.databaseConnectionManager = databaseConnectionManager;
        this.stationDAO = stationDAO;
        this.sessionManager = sessionManager;
    }

    public Long createStation(Station station) {
        sessionManager.requireAdmin();
        try (Connection connection = databaseConnectionManager.getConnection()) {
            Long stationId = stationDAO.createStation(connection, station);
            logger.info("Station created successfully with ID: {}", stationId);
            return stationId;
        } 
        catch (SQLException e) {
            logger.error("Failed to create station.", e);
            throw new RuntimeException("Unable to create station.", e);
        }
    }

    public boolean updateStation(Station station) {
        sessionManager.requireAdmin();
        try (Connection connection = databaseConnectionManager.getConnection()) {
            int rowsUpdated = stationDAO.updateStation(connection, station);
            if (rowsUpdated > 0) {
                logger.info("Station updated: {}", station.getStationId());
                return true;
            }
            return false;
        } 
        catch (SQLException e) {
            logger.error("Failed to update station.", e);
            throw new RuntimeException("Unable to update station.", e);
        }
    }

    public Station getStationById(Long stationId) {
        try (Connection connection = databaseConnectionManager.getConnection()) {
            return stationDAO.findStationById(connection, stationId);
        } 
        catch (SQLException e) {
            logger.error("Failed to find station by ID: {}", stationId, e);
            throw new RuntimeException("Unable to find station.", e);
        }
    }

    public Station getStationByCode(String stationCode) {
        try (Connection connection = databaseConnectionManager.getConnection()) {
            return stationDAO.findStationByCode(connection, stationCode);
        } 
        catch (SQLException e) {
            logger.error("Failed to find station by code: {}", stationCode, e);
            throw new RuntimeException("Unable to find station.", e);
        }
    }

    public List<Station> getAllStations() {
        try (Connection connection = databaseConnectionManager.getConnection()) {
            return stationDAO.findAllStations(connection);
        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve stations.", e);
            throw new RuntimeException("Unable to retrieve stations.", e);
        }
    }
}
