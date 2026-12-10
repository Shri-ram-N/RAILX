package com.railx.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.PassengerDAO;
import com.railx.dao.TrainDAO;
import com.railx.dto.BookingRequestDTO;
import com.railx.dto.BookingResponseDTO;
import com.railx.dto.PassengerDTO;
import com.railx.dto.SeatAvailabilityDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.model.BookingPassenger;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.TravelClass;
import com.railx.util.TransactionManager;

public class BookingService {
    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);
    private final TrainDAO trainDAO;
    private final TransactionManager transactionManager;
    private final PassengerDAO passengerDAO;

    public BookingService(TrainDAO trainDAO,PassengerDAO passengerDAO, TransactionManager transactionManager) {
        this.trainDAO = trainDAO;
        this.transactionManager = transactionManager;
        this.passengerDAO = passengerDAO;
    }

    private void validateBookingRequest(Long userId, BookingRequestDTO request) {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("Invalid user ID");
        if (request == null) throw new IllegalArgumentException("Booking request cannot be null");
        if (request.getTrainRunId() == null || request.getTrainRunId() <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (request.getSourceStopId() == null || request.getSourceStopId() <= 0)  throw new IllegalArgumentException("Invalid source stop ID");
        if (request.getDestinationStopId() == null || request.getDestinationStopId() <= 0) throw new IllegalArgumentException("Invalid destination stop ID");
        if (request.getSourceStopId().equals(request.getDestinationStopId())) throw new IllegalArgumentException("Source and destination cannot be the same");
        if (request.getTravelClass() == null) throw new IllegalArgumentException("Travel class cannot be null");
        if (request.getPassengers() == null || request.getPassengers().isEmpty()) throw new IllegalArgumentException("At least one passenger is required");

        for (PassengerDTO passenger : request.getPassengers()) {
            if (passenger == null) throw new IllegalArgumentException("Passenger details cannot be null");
            if (passenger.getPassengerProfileId() != null && passenger.getPassengerProfileId() <= 0) throw new IllegalArgumentException("Invalid passenger profile ID");
            if (passenger.getPassengerName() == null || passenger.getPassengerName().isBlank())  throw new IllegalArgumentException("Passenger name cannot be empty");
            if (passenger.getPassengerAge() == null || passenger.getPassengerAge() < 0) throw new IllegalArgumentException("Invalid passenger age");
            if (passenger.getPassengerGender() == null) throw new IllegalArgumentException("Passenger gender cannot be null");
        }

        logger.debug("Booking request validation successful for user ID: {}", userId);
    }

    public BookingResponseDTO bookTicket(Long userId, BookingRequestDTO request) {
        validateBookingRequest(userId, request);
        try (Connection connection = transactionManager.begin()) {
            try {
                validateJourney(connection, request);
                validateTravelClass(connection, request);
                validatePassengerProfiles(connection, userId, request);
                SeatAvailabilityDTO availability = validateSeatAvailability(connection, request);
                int totalPassengers = request.getPassengers().size();
                int confirmedPassengers = Math.min(totalPassengers, availability.getAvailableConfirmed());
                int remainingPassengers = totalPassengers - confirmedPassengers;
                int racPassengers = Math.min(remainingPassengers, availability.getAvailableRacPositions());
                int waitlistedPassengers = remainingPassengers - racPassengers;

                List<BookingPassengerStatus> passengerStatuses = new ArrayList<>();
                BookingPassengerStatus status;
                for (int i=0;i<totalPassengers;i++) {
                    if (i < confirmedPassengers) {
                        status = BookingPassengerStatus.CONFIRMED;
                    } 
                    else if (i < confirmedPassengers + racPassengers) {
                        status = BookingPassengerStatus.RAC;
                    } 
                    else {
                        status = BookingPassengerStatus.WAITLISTED;
                    }
                    passengerStatuses.add(status);
                }

                List<BookingPassenger> passengers = new ArrayList<>();

                for (int i=0;i<totalPassengers;i++) {
                    PassengerDTO passenger = request.getPassengers().get(i);
                    BookingPassengerStatus tempStatus = passengerStatuses.get(i);
                    BookingPassenger temp = new BookingPassenger();
                    temp.setPassengerProfileId(passenger.getPassengerProfileId());
                    temp.setPassengerName(passenger.getPassengerName());
                    temp.setPassengerAge(passenger.getPassengerAge());
                    temp.setPassengerGender(passenger.getPassengerGender());
                    temp.setReservationStatus(tempStatus);
                    passengers.add(temp);
                }

                transactionManager.commit(connection);

                return null;
            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                    logger.error("Rollback failed for user ID: {}", userId,rollbackException);
                }

                logger.error("Booking transaction failed for user ID: {}", userId, e);
                if (e instanceof SQLException) {
                    throw new RuntimeException("Database error during booking", e);
                }
                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close booking connection for user ID: {}",userId,e);
            throw new RuntimeException("Unable to process booking", e);
        }
    }

    private void validateJourney(Connection connection, BookingRequestDTO request) throws SQLException {
        boolean validJourney = trainDAO.validateJourneyStops(connection,request.getTrainRunId(),request.getSourceStopId(),request.getDestinationStopId());
        if (!validJourney) {
            logger.warn("Invalid journey requested for train run ID: {}", request.getTrainRunId());
            throw new IllegalArgumentException("Invalid journey or train run is not scheduled");
        }
        logger.debug("Journey validation successful for train run ID: {}", request.getTrainRunId());
    }

    private void validatePassengerProfiles(Connection connection,Long userId, BookingRequestDTO request) throws SQLException {
        for (PassengerDTO passenger : request.getPassengers()){
            if (passenger.getPassengerProfileId() == null){
                continue;
            }
            boolean valid = passengerDAO.existsByIdAndUserId(connection, passenger.getPassengerProfileId(), userId);
            if (!valid) throw new IllegalArgumentException("Passenger profile does not belong to the logged-in user");
        }
    }

    private SeatAvailabilityDTO validateSeatAvailability(Connection connection, BookingRequestDTO request) throws SQLException {
        int[] sequences = getJourneySequences(connection, request);
        SeatAvailabilityDTO availability = trainDAO.getSeatAvailability(connection,request.getTrainRunId(),request.getTravelClass(),sequences[0],sequences[1]);

        if (availability == null) throw new IllegalArgumentException("Train run not found or not scheduled");

        logger.debug("Retrieved seat availability for train run ID: {}, class: {}",request.getTrainRunId(),request.getTravelClass());
        return availability;
    }

    private int[] getJourneySequences(Connection connection, BookingRequestDTO request) throws SQLException {
        List<TrainRouteStopDTO> route = trainDAO.getTrainRoute(connection, request.getTrainRunId());
        Integer sourceSequence = null;
        Integer destinationSequence = null;
        for (TrainRouteStopDTO stop : route) {
            if (stop.getStopId().equals(request.getSourceStopId())) sourceSequence = stop.getStopSequence();
            if (stop.getStopId().equals(request.getDestinationStopId())) destinationSequence = stop.getStopSequence();
            if (sourceSequence != null && destinationSequence != null) break;
        }
        if (sourceSequence == null || destinationSequence == null) throw new IllegalArgumentException("Source or destination stop not found in train route");
        return new int[]{sourceSequence, destinationSequence};
    }

    private void validateTravelClass(Connection connection,BookingRequestDTO request) throws SQLException {
        List<TravelClass> classes = trainDAO.getAvailableClasses(connection, request.getTrainRunId());
        if (!classes.contains(request.getTravelClass())) throw new IllegalArgumentException("Requested Class is not available in Train");
    }
}