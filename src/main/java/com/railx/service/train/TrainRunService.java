
package com.railx.service.train;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.TrainRunDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.database.JdbcTransactionManager;
import com.railx.model.TrainRun;
import com.railx.model.TrainStop;
import com.railx.model.enums.TrainRunStatus;
import com.railx.service.auth.SessionManager;

public class TrainRunService {
    private static final Logger logger = LoggerFactory.getLogger(TrainRunService.class);
    private final DatabaseConnectionManager databaseConnectionManager;
    private final JdbcTransactionManager transactionManager;
    private final TrainRunDAO trainRunDAO;
    private final SessionManager sessionManager;

    public TrainRunService(DatabaseConnectionManager databaseConnectionManager, JdbcTransactionManager transactionManager, TrainRunDAO trainRunDAO, SessionManager sessionManager) {
        this.databaseConnectionManager = databaseConnectionManager;
        this.transactionManager = transactionManager;
        this.trainRunDAO = trainRunDAO;
        this.sessionManager = sessionManager;
    }

    public Long createTrainRun(TrainRun trainRun) {
        sessionManager.requireAdmin();
        validateTrainRun(trainRun, false);
        if (trainRun.getStatus() == null) trainRun.setStatus(TrainRunStatus.SCHEDULED);

        try (Connection connection = databaseConnectionManager.getConnection()) {
            Long trainRunId = trainRunDAO.createTrainRun(connection, trainRun);
            logger.info("Train run created successfully with ID: {}", trainRunId);
            return trainRunId;
        } 
        catch (SQLException e) {
            logger.error("Failed to create train run.", e);
            throw new RuntimeException("Unable to create train run.", e);
        }
    }

    public boolean updateTrainRun(TrainRun trainRun) {
        sessionManager.requireAdmin();
        validateTrainRun(trainRun, true);

        try (Connection connection = databaseConnectionManager.getConnection()) {
            TrainRun existing = trainRunDAO.findTrainRunById(connection, trainRun.getTrainRunId());

            if (existing == null) throw new IllegalArgumentException("Train run not found.");

            if (!existing.getSourceStationId().equals(trainRun.getSourceStationId()) || !existing.getDestinationStationId().equals(trainRun.getDestinationStationId())) {
                throw new IllegalArgumentException("Source and destination cannot be changed through schedule updates.");
            }

            int rows = trainRunDAO.updateTrainRun(connection, trainRun);
            if (rows > 0) logger.info("Train run updated: {}", trainRun.getTrainRunId());
            return rows > 0;
        }
        catch (SQLException e) {
            logger.error("Failed to update train run: {}", trainRun.getTrainRunId(), e);
            throw new RuntimeException("Unable to update train run.", e);
        }
    }

    public int addRouteStops(Long trainRunId, List<TrainStop> stops) {
        sessionManager.requireAdmin();
        if (trainRunId == null || trainRunId <= 0 || stops == null || stops.isEmpty()) throw new IllegalArgumentException("Valid train run ID and route stops are required.");
        Connection connection = null;
        try {
            connection = transactionManager.begin();

            TrainRun trainRun = trainRunDAO.findTrainRunById(connection, trainRunId);
            if (trainRun == null) throw new IllegalArgumentException("Train run not found.");
            if (trainRun.getStatus() != TrainRunStatus.SCHEDULED) throw new IllegalArgumentException("Route stops can only be added to scheduled train runs.");
            validateRouteStops(trainRun, trainRunId, stops);
            int rows = trainRunDAO.addRouteStops(connection, trainRunId, stops);
            transactionManager.commit(connection);
            logger.info("Added {} route stops to train run {}", rows, trainRunId);
            return rows;

        } 
        catch (SQLException | RuntimeException e) {
            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }
            logger.error("Failed to add route stops for train run: {}", trainRunId, e);
            throw new RuntimeException("Unable to add route stops.", e);

        } 
        finally {
            if (connection != null) {
                try {
                    connection.close();
                } 
                catch (SQLException e) {
                    logger.warn("Failed to close transaction connection.", e);
                }
            }
        }
    }

    public boolean cancelTrainRun(Long trainRunId) {
        sessionManager.requireAdmin();
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID.");

        try (Connection connection = databaseConnectionManager.getConnection()) {
            int rows = trainRunDAO.updateTrainRunStatus(connection, trainRunId, TrainRunStatus.CANCELLED);
            if (rows > 0) logger.info("Train run cancelled: {}", trainRunId);
            return rows > 0;

        } 
        catch (SQLException e) {
            logger.error("Failed to cancel train run: {}", trainRunId, e);
            throw new RuntimeException("Unable to cancel train run.", e);
        }
    }

    public List<TrainRun> getAllTrainRuns() {
        sessionManager.requireAdmin();

        try (Connection connection = databaseConnectionManager.getConnection()) {
            return trainRunDAO.findAllTrainRuns(connection);
        }
        catch (SQLException e) {
            logger.error("Failed to retrieve train runs.", e);
            throw new RuntimeException("Unable to retrieve train runs.", e);
        }
    }

    private void validateTrainRun(TrainRun trainRun, boolean requireId) {
        if (trainRun == null || trainRun.getTrainId() == null || trainRun.getTrainId() <= 0|| trainRun.getJourneyDate() == null || trainRun.getArrivalDatetime() == null || trainRun.getDepartureDatetime() == null || trainRun.getSourceStationId() == null || trainRun.getSourceStationId() <= 0 || trainRun.getDestinationStationId() == null || trainRun.getDestinationStationId() <= 0) throw new IllegalArgumentException("Valid train run details are required.");
        if (requireId && (trainRun.getTrainRunId() == null || trainRun.getTrainRunId() <= 0)) throw new IllegalArgumentException("Invalid train run ID.");
        if (trainRun.getJourneyDate().isBefore(LocalDate.now())) throw new IllegalArgumentException("Journey date cannot be in the past.");
        if (!trainRun.getArrivalDatetime().isAfter(trainRun.getDepartureDatetime())) throw new IllegalArgumentException("Arrival must be after departure.");
        if (trainRun.getSourceStationId().equals(trainRun.getDestinationStationId())) throw new IllegalArgumentException("Source and destination stations cannot be the same.");
    }

    private void validateRouteStops(TrainRun trainRun, Long trainRunId, List<TrainStop> stops) {
        Set<Long> stationIds = new HashSet<>();
        for (int i=0;i<stops.size();i++) {
            TrainStop stop = stops.get(i);

            if (stop == null || stop.getStationId() == null || stop.getStationId() <= 0 || stop.getStopSequence() <= 0 || stop.getDayOffset() < 0) throw new IllegalArgumentException("Invalid route stop details.");
            if (stop.getStopSequence() != i+1) throw new IllegalArgumentException("Route stop sequences must be continuous starting from 1.");
            if (stop.getTrainRunId() != null && !stop.getTrainRunId().equals(trainRunId)) throw new IllegalArgumentException("Route stop belongs to a different train run.");
            if (!stationIds.add(stop.getStationId())) throw new IllegalArgumentException("Duplicate stations are not allowed in a route.");
        }
        if (!stops.get(0).getStationId().equals(trainRun.getSourceStationId())) throw new IllegalArgumentException("First route stop must match the source station.");
        if (!stops.get(stops.size() - 1).getStationId().equals(trainRun.getDestinationStationId())) throw new IllegalArgumentException("Last route stop must match the destination station.");
    }
}
