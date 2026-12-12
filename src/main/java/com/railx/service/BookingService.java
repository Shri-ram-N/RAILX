package com.railx.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.PassengerDAO;
import com.railx.dao.TrainDAO;
import com.railx.database.TransactionManager;
import com.railx.dto.BookingRequestDTO;
import com.railx.dto.BookingResponseDTO;
import com.railx.dto.PassengerDTO;
import com.railx.dto.SeatAvailabilityDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.Booking;
import com.railx.model.BookingPassenger;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.model.enums.TravelClass;
import com.railx.util.PnrGenerator;

public class BookingService {
    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);
    private final TrainDAO trainDAO;
    private final TransactionManager transactionManager;
    private final PassengerDAO passengerDAO;
    private final BookingPassengerDAO bookingPassengerDAO;
    private final BookingDAO bookingDAO;
    private final FareService fareService;

    public BookingService(TrainDAO trainDAO,PassengerDAO passengerDAO, TransactionManager transactionManager, BookingPassengerDAO bookingPassengerDAO, BookingDAO bookingDAO, FareService fareService) {
        this.trainDAO = trainDAO;
        this.transactionManager = transactionManager;
        this.passengerDAO = passengerDAO;
        this.bookingPassengerDAO = bookingPassengerDAO;
        this.bookingDAO = bookingDAO;
        this.fareService = fareService;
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
    }

    public BookingResponseDTO bookTicket(Long userId, BookingRequestDTO request) {
        validateBookingRequest(userId, request);
        try (Connection connection = transactionManager.begin()) {
            try {
                validateJourney(connection, request);
                validateTravelClass(connection, request);
                validatePassengerProfiles(connection, userId, request);
                int sequences[] = getJourneySequences(connection, request);
                SeatAvailabilityDTO availability = validateSeatAvailability(connection, request, sequences);
                int totalPassengers = request.getPassengers().size();
                int confirmedPassengers = Math.min(totalPassengers, availability.getAvailableConfirmed());
                int remainingPassengers = totalPassengers - confirmedPassengers;
                int racPassengers = Math.min(remainingPassengers, availability.getAvailableRacPositions());
                int waitlistedPassengers = remainingPassengers - racPassengers;

                List<BookingPassengerStatus> passengerStatuses = new ArrayList<>();
                BookingPassengerStatus status;
                for (int i=0;i<totalPassengers;i++) {
                    if (i<confirmedPassengers) status = BookingPassengerStatus.CONFIRMED;
                    else if (i<confirmedPassengers+racPassengers) status = BookingPassengerStatus.RAC;
                    else status = BookingPassengerStatus.WAITLISTED;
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

                int maxQueuePosition = bookingPassengerDAO.getMaxQueuePosition(connection,request.getTrainRunId(),request.getTravelClass(),sequences[0],sequences[1]);
                int nextQueuePosition = maxQueuePosition + 1;
                assignQueuePositions(passengers,nextQueuePosition);

                Booking booking = new Booking();
                booking.setPnr(PnrGenerator.generate());
                booking.setUserId(userId);
                booking.setTrainRunId(request.getTrainRunId());
                booking.setSourceStopId(request.getSourceStopId());
                booking.setDestinationStopId(request.getDestinationStopId());
                booking.setBookingStatus(BookingStatus.CONFIRMED);
                booking.setPaymentStatus(PaymentStatus.PENDING);
                booking.setTravelClass(request.getTravelClass());

                TrainSearchResponseDTO res =  trainDAO.getTrainRunDetails(connection, request.getTrainRunId());
                if (res == null) throw new IllegalArgumentException("Train run not found");
                LocalDate journeyDate = res.getJourneyDate();
                int segments = sequences[1] - sequences[0];
                BigDecimal passengerFare = fareService.calculateFare(journeyDate, segments, request.getTravelClass());
                BigDecimal totalFare = passengerFare.multiply(BigDecimal.valueOf(totalPassengers));
                booking.setTotalFare(totalFare);
                Long bookingId = bookingDAO.createBooking(connection, booking);
                int insertedCount = bookingPassengerDAO.insertBookingPassengers(connection, bookingId, passengers, passengerFare);
                if (insertedCount != totalPassengers) throw new SQLException("Not all booking passengers were inserted");
                // transactionManager.commit(connection);
                return null;
            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException a) {
                    e.addSuppressed(a);
                    logger.error("Rollback failed for user ID: {}", userId,a);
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

    private SeatAvailabilityDTO validateSeatAvailability(Connection connection, BookingRequestDTO request, int sequences[]) throws SQLException {
        SeatAvailabilityDTO availability = trainDAO.getSeatAvailability(connection,request.getTrainRunId(),request.getTravelClass(),sequences[0],sequences[1]);

        if (availability == null) throw new IllegalArgumentException("Train run not found or not scheduled");
        return availability;
    }

    private void assignQueuePositions(List<BookingPassenger> passengers, int nextQueuePosition) {
        for (BookingPassenger passenger : passengers){
            if (passenger.getReservationStatus() == BookingPassengerStatus.WAITLISTED) passenger.setQueuePosition(nextQueuePosition++);
        }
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