package com.railx.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.TrainDAO;
import com.railx.dto.SeatAvailabilityDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.enums.TravelClass;
import com.railx.util.DatabaseConnectionManager;

public class TrainService {
    private final DatabaseConnectionManager databaseConnectionManager;
    private final TrainDAO trainDAO;
    private static final Logger logger = LoggerFactory.getLogger(TrainService.class);

    public TrainService(DatabaseConnectionManager databaseConnectionManager, TrainDAO trainDAO) {
        this.databaseConnectionManager = databaseConnectionManager;
        this.trainDAO = trainDAO;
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
            logger.info("Retrieved route for train run ID: {} with {} stops",trainRunId, route.size());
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
            logger.info("Retrieved train details for train run ID: {}", trainRunId);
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
}