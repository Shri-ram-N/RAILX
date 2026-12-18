package com.railx.service.train;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.TrainDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.dto.SeatAvailabilityDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.Train;
import com.railx.model.enums.TrainStatus;
import com.railx.model.enums.TravelClass;
import com.railx.service.auth.SessionManager;

public class TrainService {
    private static final Logger logger = LoggerFactory.getLogger(TrainService.class);
    private final DatabaseConnectionManager databaseConnectionManager;
    private final TrainDAO trainDAO;
    private final SessionManager sessionManager;

    public TrainService(DatabaseConnectionManager databaseConnectionManager, TrainDAO trainDAO, SessionManager sessionManager) {
        this.databaseConnectionManager = databaseConnectionManager;
        this.trainDAO = trainDAO;
        this.sessionManager = sessionManager;
    }

    public List<TrainSearchResponseDTO> searchTrains(TrainSearchRequestDTO request){
        if (request == null) throw new IllegalArgumentException("Request object cannot be null");
        if (request.getSourceStationCode() == null || request.getSourceStationCode().isBlank()) throw new IllegalArgumentException("Source station code cannot be empty");
        if (request.getDestinationStationCode() == null || request.getDestinationStationCode().isBlank()) throw new IllegalArgumentException("Destination station code cannot be empty");
        if (request.getJourneyDate() == null) throw new IllegalArgumentException("Journey date cannot be null");
        if (request.getJourneyDate().isBefore(LocalDate.now())) throw new IllegalArgumentException("Journey date cannot be in the past");
        if (request.getSourceStationCode().trim().equalsIgnoreCase(request.getDestinationStationCode().trim())) throw new IllegalArgumentException("Source and destination stations cannot be the same");
        
        try (Connection connection = databaseConnectionManager.getConnection()){  
            String source = request.getSourceStationCode().trim().toUpperCase(Locale.ROOT);
            String destination = request.getDestinationStationCode().trim().toUpperCase(Locale.ROOT);
            TrainSearchRequestDTO normalizedRequest = new TrainSearchRequestDTO(source,destination,request.getJourneyDate(),request.getTravelClass());
            return trainDAO.searchTrains(connection,normalizedRequest);
        } 
        catch (SQLException e) {
            logger.error("Train search failed due to a database error", e);
            throw new RuntimeException("Unable to search trains", e);
        }
    }

    public List<TrainRouteStopDTO> getTrainRoute(Long trainRunId) {
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");

        try (Connection con = databaseConnectionManager.getConnection()) {
            List<TrainRouteStopDTO> route = trainDAO.getTrainRoute(con,trainRunId);
            return route;
        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve route for train run ID: {}", trainRunId, e);
            throw new RuntimeException("Unable to retrieve train route", e);
        }
    }

    public TrainSearchResponseDTO getTrainRunDetails(Long trainRunId) {
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");

        try (Connection con = databaseConnectionManager.getConnection()) {
            TrainSearchResponseDTO response = trainDAO.getTrainRunDetails(con, trainRunId);
            if (response == null) {
                logger.warn("No train found for train run ID: {}", trainRunId);
                throw new IllegalArgumentException("Train run not found");
            }
            return response;

        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve train details for train run ID: {}", trainRunId, e);
            throw new RuntimeException("Unable to retrieve train details", e);
        }
    }

    public List<TravelClass> getAvailableClasses(Long trainRunId) {
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");

        try (Connection con = databaseConnectionManager.getConnection()) {
            TrainSearchResponseDTO train = trainDAO.getTrainRunDetails(con, trainRunId);

            if (train == null) {
                logger.warn("Train run not found: {}", trainRunId);
                throw new IllegalArgumentException("Train run not found");
            }

            List<TravelClass> response = trainDAO.getAvailableClasses(con, trainRunId);
            logger.info("Retrieved {} available classes for train run ID: {}", response.size(), trainRunId);
            return response;

        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve available classes for train run ID: {}", trainRunId, e);
            throw new RuntimeException("Unable to retrieve available classes", e);
        }
    }

    public SeatAvailabilityDTO getSeatAvailability(Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) {
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");
        if (sourceSequence <= 0) throw new IllegalArgumentException("Invalid source sequence");
        if (destinationSequence <= sourceSequence) throw new IllegalArgumentException("Destination sequence must be greater than source sequence");

        try (Connection connection = databaseConnectionManager.getConnection()) {
            SeatAvailabilityDTO response = trainDAO.getSeatAvailability(connection, trainRunId, travelClass, sourceSequence, destinationSequence);

            if (response == null) {
                logger.warn("Seat availability not found for train run ID: {}", trainRunId);
                throw new IllegalArgumentException("Train run not found or not scheduled");
            }

            logger.info("Retrieved seat availability for train run ID: {}, class: {}",trainRunId, travelClass);
            return response;
        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve seat availability for train run ID: {}", trainRunId, e);
            throw new RuntimeException("Unable to retrieve seat availability", e);
        }
    }

    public Long createTrain(Train train) {
        sessionManager.requireAdmin();
        if (train == null) throw new IllegalArgumentException("Train cannot be null");
        validateTrainNumber(train.getTrainNumber());
        if (train.getTrainName() == null || train.getTrainName().isBlank()) throw new IllegalArgumentException("Train name is required");

        train.setTrainNumber(train.getTrainNumber().trim());
        train.setTrainName(train.getTrainName().trim());

        if (train.getStatus() == null) train.setStatus(TrainStatus.ACTIVE);

        try (Connection connection = databaseConnectionManager.getConnection()) {
            Long trainId = trainDAO.createTrain(connection, train);
            logger.info("Train created successfully with ID: {}", trainId);
            return trainId;
        } 
        catch (SQLException e) {
            logger.error("Failed to create train", e);
            throw new RuntimeException("Unable to create train", e);
        }
    }

    public boolean updateTrain(Train train) {
        sessionManager.requireAdmin();
        if (train == null || train.getId() == null || train.getId() <= 0) throw new IllegalArgumentException("Invalid train");
        validateTrainNumber(train.getTrainNumber());
        if (train.getTrainName() == null || train.getTrainName().isBlank()) throw new IllegalArgumentException("Train name is required");

        train.setTrainNumber(train.getTrainNumber().trim());
        train.setTrainName(train.getTrainName().trim());

        try (Connection connection = databaseConnectionManager.getConnection()) {
            int rows = trainDAO.updateTrain(connection, train);
            if (rows > 0) logger.info("Train updated: {}", train.getId());
            return rows > 0;
        } 
        catch (SQLException e) {
            logger.error("Failed to update train {}", train.getId(), e);
            throw new RuntimeException("Unable to update train", e);
        }
    }

    public Train getTrainById(Long trainId) {
        sessionManager.requireAdmin();
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");

        try (Connection connection = databaseConnectionManager.getConnection()) {
            Train train = trainDAO.findTrainById(connection, trainId);
            if (train == null) throw new IllegalArgumentException("Train not found");
            return train;
        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve train {}", trainId, e);
            throw new RuntimeException("Unable to retrieve train", e);
        }
    }

    public List<Train> getAllTrains() {
        sessionManager.requireAdmin();
        try (Connection connection = databaseConnectionManager.getConnection()) {
            return trainDAO.findAllTrains(connection);
        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve trains", e);
            throw new RuntimeException("Unable to retrieve trains", e);
        }
    }

    public boolean updateTrainStatus(Long trainId, TrainStatus status) {
        sessionManager.requireAdmin();
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");
        if (status == null) throw new IllegalArgumentException("Train status cannot be null");

        try (Connection connection = databaseConnectionManager.getConnection()) {
            int rows = trainDAO.updateTrainStatus(connection, trainId, status);
            if (rows > 0) logger.info("Train {} status changed to {}", trainId, status);
            return rows > 0;
        } 
        catch (SQLException e) {
            logger.error("Failed to update train status for {}", trainId, e);
            throw new RuntimeException("Unable to update train status", e);
        }
    }

    private void validateTrainNumber(String trainNumber) {
        if (trainNumber == null || !trainNumber.trim().matches("\\d{5}")) {
            throw new IllegalArgumentException("Train number must contain exactly 5 digits.");
        }
    }
}