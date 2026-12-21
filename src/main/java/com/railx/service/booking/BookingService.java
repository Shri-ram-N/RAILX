package com.railx.service.booking;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.PassengerDAO;
import com.railx.dao.SeatAllocationDAO;
import com.railx.dao.TrainDAO;
import com.railx.database.TransactionManager;
import com.railx.dto.BookingPassengerResponseDTO;
import com.railx.dto.BookingRequestDTO;
import com.railx.dto.BookingResponseDTO;
import com.railx.dto.PassengerDTO;
import com.railx.dto.SeatAllocationResponseDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.event.ApplicationEventPublisher;
import com.railx.event.booking.BookingCreatedEvent;
import com.railx.model.Berth;
import com.railx.model.Booking;
import com.railx.model.BookingPassenger;
import com.railx.model.SeatAllocation;
import com.railx.model.enums.AllocationStatus;
import com.railx.model.enums.AllocationType;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.PaymentStatus;
import com.railx.model.enums.TravelClass;
import com.railx.service.auth.SessionManager;
import com.railx.service.fare.FareService;
import com.railx.util.PnrGenerator;

public class BookingService {
    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);
    private final TrainDAO trainDAO;
    private final TransactionManager transactionManager;
    private final PassengerDAO passengerDAO;
    private final BookingPassengerDAO bookingPassengerDAO;
    private final BookingDAO bookingDAO;
    private final FareService fareService;
    private final SeatAllocationDAO seatAllocationDAO;
    private final SessionManager sessionManager;
    private final ApplicationEventPublisher applicationEventPublisher;

    public BookingService(TrainDAO trainDAO, TransactionManager transactionManager, PassengerDAO passengerDAO, BookingPassengerDAO bookingPassengerDAO, BookingDAO bookingDAO, FareService fareService, SeatAllocationDAO seatAllocationDAO, SessionManager sessionManager, ApplicationEventPublisher applicationEventPublisher) {
        this.trainDAO = trainDAO;
        this.transactionManager = transactionManager;
        this.passengerDAO = passengerDAO;
        this.bookingPassengerDAO = bookingPassengerDAO;
        this.bookingDAO = bookingDAO;
        this.fareService = fareService;
        this.seatAllocationDAO = seatAllocationDAO;
        this.sessionManager = sessionManager;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    private void validateBookingRequest(BookingRequestDTO request) {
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

    public BookingResponseDTO bookTicket(BookingRequestDTO request){
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");
        validateBookingRequest(request);

        try (Connection connection = transactionManager.begin()) {
            try {
                validateJourney(connection, request);
                validateTravelClass(connection, request);
                validatePassengerProfiles(connection, userId, request);

                int[] sequences = getJourneySequences(connection, request);

                List<Berth> availableBerths = seatAllocationDAO.findAvailableConfirmedBerths(connection,request.getTrainRunId(),request.getTravelClass(),sequences[0],sequences[1]);
                Map<Long, List<Integer>> availableRacPositions = seatAllocationDAO.findAvailableRacPositions(connection,request.getTrainRunId(),request.getTravelClass(),sequences[0],sequences[1]);

                int totalPassengers = request.getPassengers().size();
                int confirmedPassengers = Math.min(totalPassengers,availableBerths.size());
                int availableRacCount = countAvailableRacPositions(availableRacPositions,availableBerths,confirmedPassengers);
                int remainingPassengers = totalPassengers - confirmedPassengers;
                int racPassengers = Math.min(remainingPassengers,availableRacCount);

                List<BookingPassengerStatus> passengerStatuses = new ArrayList<>();

                for (int i=0;i<totalPassengers;i++) {
                    BookingPassengerStatus status;

                    if (i < confirmedPassengers) status = BookingPassengerStatus.CONFIRMED;
                    else if (i < confirmedPassengers + racPassengers) status = BookingPassengerStatus.RAC;
                    else status = BookingPassengerStatus.WAITLISTED;

                    passengerStatuses.add(status);
                }

                List<BookingPassenger> passengers = new ArrayList<>();

                for (int i=0;i<totalPassengers;i++) {
                    PassengerDTO passengerDTO = request.getPassengers().get(i);
                    BookingPassenger passenger = new BookingPassenger();
                    passenger.setPassengerProfileId(passengerDTO.getPassengerProfileId());
                    passenger.setPassengerName(passengerDTO.getPassengerName());
                    passenger.setPassengerAge(passengerDTO.getPassengerAge());
                    passenger.setPassengerGender(passengerDTO.getPassengerGender());
                    passenger.setReservationStatus(passengerStatuses.get(i));
                    passengers.add(passenger);
                }

                int maxQueuePosition = bookingPassengerDAO.getMaxQueuePosition(connection,request.getTrainRunId(),request.getTravelClass(),sequences[0],sequences[1]);

                assignQueuePositions(passengers, maxQueuePosition + 1);

                TrainSearchResponseDTO trainDetails =trainDAO.getTrainRunDetails(connection,request.getTrainRunId());

                if (trainDetails == null) throw new IllegalArgumentException("Train run not found");

                LocalDate journeyDate = trainDetails.getJourneyDate();
                int segments = sequences[1] - sequences[0];
                BigDecimal passengerFare = fareService.calculateFare(journeyDate,segments,request.getTravelClass());

                BigDecimal totalFare = passengerFare.multiply(BigDecimal.valueOf(totalPassengers));

                Booking booking = new Booking();

                String pnr = PnrGenerator.generate();

                booking.setPnr(pnr);
                booking.setUserId(userId);
                booking.setTrainRunId(request.getTrainRunId());
                booking.setSourceStopId(request.getSourceStopId());
                booking.setDestinationStopId(request.getDestinationStopId());
                booking.setTravelClass(request.getTravelClass());
                booking.setBookingStatus(BookingStatus.PENDING_PAYMENT);
                booking.setPaymentStatus(PaymentStatus.PENDING);
                booking.setTotalFare(totalFare);
                booking.setPaymentDeadline(LocalDateTime.now().plusMinutes(10));

                Long bookingId = bookingDAO.createBooking(connection,booking);
                List<BookingPassenger> insertedPassengers =bookingPassengerDAO.insertBookingPassengers(connection,bookingId,passengers,passengerFare);

                if (insertedPassengers == null || insertedPassengers.size() != totalPassengers) throw new SQLException("Not all booking passengers were inserted");

                for (BookingPassenger passenger : insertedPassengers) {
                    if (passenger.getId() == null || passenger.getId() <= 0) throw new SQLException("Invalid generated booking passenger ID");
                }

                List<SeatAllocation> confirmedAllocations = createConfirmedAllocations(insertedPassengers,availableBerths,request.getTrainRunId(),sequences[0], sequences[1]);
                List<SeatAllocation> racAllocations = createRacAllocations(insertedPassengers, availableRacPositions,request.getTrainRunId(),sequences[0],sequences[1],confirmedAllocations);

                List<SeatAllocation> allAllocations = new ArrayList<>(confirmedAllocations);

                allAllocations.addAll(racAllocations);

                if (!allAllocations.isEmpty()) {
                    int insertedAllocations = seatAllocationDAO.insertSeatAllocations(connection,allAllocations);
                    int expectedAllocations = confirmedPassengers + racPassengers;
                    if (insertedAllocations != expectedAllocations) throw new SQLException("Not all seat allocations were inserted");
                }

                List<BookingPassengerResponseDTO> passengerDetails = new ArrayList<>();

                for (BookingPassenger passenger : insertedPassengers) {
                    passengerDetails.add(createPassengerResponse(connection, passenger));
                }

                BookingResponseDTO response = new BookingResponseDTO(bookingId, booking.getPnr(), trainDetails.getTrainName(), trainDetails.getSourceStationName(), trainDetails.getDestinationStationName(), passengerDetails, booking.getTotalFare(), booking.getBookingStatus(), booking.getPaymentStatus(), journeyDate, booking.getTravelClass());
                transactionManager.commit(connection);
                logger.info("Booking completed successfully. PNR: {}, User ID: {}",booking.getPnr(), userId);
                applicationEventPublisher.publish(new BookingCreatedEvent(bookingId, pnr, userId));
                logger.info("Booking event published. User ID: {}", userId);
                return response;

            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                    logger.error("Rollback failed for user ID: {}",userId,e1);
                }

                logger.error("Booking transaction failed for user ID: {}",userId,e);

                if (e instanceof SQLException) throw new RuntimeException("Database error during booking",e);
                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close booking connection for user ID: {}",userId,e);
            throw new RuntimeException("Unable to process booking",e);
        }
    }

    public List<Booking> getMyBookings() {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");

        try (Connection connection = transactionManager.begin()) {
            try {
                List<Booking> bookings = bookingDAO.findBookingsByUserId(connection, userId);
                transactionManager.commit(connection);
                return bookings;

            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                    logger.error("Rollback failed while retrieving bookings for user ID: {}", userId, e1);
                }

                logger.error("Failed to retrieve bookings for user ID: {}", userId, e);
                if (e instanceof SQLException) throw new RuntimeException("Database error while retrieving bookings", e);
                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close booking connection for user ID: {}", userId, e);
            throw new RuntimeException("Unable to retrieve bookings", e);
        }
    }

    public BookingResponseDTO getBookingDetails(Long bookingId) {
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID.");
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");

        try (Connection connection = transactionManager.begin()) {
            try {
                Booking booking = bookingDAO.findById(connection, bookingId);

                if (booking == null || !userId.equals(booking.getUserId())) throw new IllegalArgumentException("Booking not found.");

                TrainSearchResponseDTO trainDetails = trainDAO.getTrainRunDetails(connection, booking.getTrainRunId());
                if (trainDetails == null) throw new IllegalStateException("Train details not found.");

                List<TrainRouteStopDTO> route = trainDAO.getTrainRoute(connection, booking.getTrainRunId());

                TrainRouteStopDTO sourceStop = null;
                TrainRouteStopDTO destinationStop = null;

                for (TrainRouteStopDTO stop : route) {
                    if (stop.getStopId().equals(booking.getSourceStopId())) sourceStop = stop;
                    if (stop.getStopId().equals(booking.getDestinationStopId())) destinationStop = stop;
                }

                if (sourceStop == null || destinationStop == null) throw new IllegalStateException("Booking journey stations not found.");

                List<BookingPassenger> passengers = bookingPassengerDAO.findAllByBookingId(connection, bookingId);
                List<BookingPassengerResponseDTO> passengerDetails = new ArrayList<>();

                for (BookingPassenger passenger : passengers) {
                    passengerDetails.add(createPassengerResponse(connection, passenger));
                }

                BookingResponseDTO response = new BookingResponseDTO(booking.getId(),booking.getPnr(),trainDetails.getTrainName(),sourceStop.getStationName(),destinationStop.getStationName(),passengerDetails, booking.getTotalFare(),booking.getBookingStatus(),booking.getPaymentStatus(),trainDetails.getJourneyDate(),booking.getTravelClass());

                transactionManager.commit(connection);
                return response;

            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                    logger.error("Booking details transaction rollback failed.", e1);
                }

                throw e;
            }
        } 
        catch (SQLException e) {
            logger.error("Failed to retrieve booking details.", e);
            throw new RuntimeException("Unable to retrieve booking details.", e);
        }
    }

    private void validateJourney(Connection connection, BookingRequestDTO request) throws SQLException {
        boolean validJourney = trainDAO.validateJourneyStops(connection,request.getTrainRunId(),request.getSourceStopId(),request.getDestinationStopId());

        if (!validJourney) {
            logger.warn("Invalid journey requested for train run ID: {}", request.getTrainRunId());
            throw new IllegalArgumentException("Invalid journey or train run is not scheduled");
        }

        TrainSearchResponseDTO trainDetails = trainDAO.getTrainRunDetails(connection,request.getTrainRunId());

        if (trainDetails == null) {
            logger.warn("Train run not found for ID: {}", request.getTrainRunId());
            throw new IllegalArgumentException("Train run not found");
        }

        LocalDate journeyDate = trainDetails.getJourneyDate();

        if (journeyDate.isBefore(LocalDate.now())) {
            logger.warn("Past journey date requested. Train run ID: {}, Journey date: {}",request.getTrainRunId(), journeyDate);
            throw new IllegalArgumentException("Cannot book tickets for a past journey");
        }
    }

    private void validatePassengerProfiles(Connection connection, Long userId, BookingRequestDTO request) throws SQLException {
        Set<Long> passengerProfileIds = new HashSet<>();

        for (PassengerDTO passenger : request.getPassengers()) {
            Long profileId = passenger.getPassengerProfileId();

            if (profileId == null) continue;
            if (!passengerProfileIds.add(profileId)) throw new IllegalArgumentException("The same passenger profile cannot be added more than once in a booking.");

            boolean valid = passengerDAO.existsByIdAndUserId(connection, profileId, userId);

            if (!valid) throw new IllegalArgumentException("Passenger profile does not belong to the logged-in user.");
        }
    }

    private void assignQueuePositions(List<BookingPassenger> passengers, int nextQueuePosition) {
        for (BookingPassenger passenger : passengers){
            if (passenger.getReservationStatus() == BookingPassengerStatus.WAITLISTED) passenger.setQueuePosition(nextQueuePosition++);
        }
    }

    private List<SeatAllocation> createConfirmedAllocations(List<BookingPassenger> passengers, List<Berth> availableBerths, Long trainRunId, int sourceSequence, int destinationSequence) throws SQLException {
        if (passengers == null) throw new IllegalArgumentException("Passengers cannot be null");
        if (availableBerths == null) throw new IllegalArgumentException("Available berths cannot be null");
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (sourceSequence <= 0 || destinationSequence <= sourceSequence) throw new IllegalArgumentException("Invalid journey sequences");

        List<SeatAllocation> allocations = new ArrayList<>();
        int berthIdx = 0;

        for (BookingPassenger passenger : passengers) {
            if (passenger == null) throw new IllegalArgumentException("Passenger cannot be null");

            if (passenger.getReservationStatus() == BookingPassengerStatus.CONFIRMED) {
                if (berthIdx >= availableBerths.size()) throw new SQLException("Not enough available berths for confirmed passengers");

                Berth berth = availableBerths.get(berthIdx);

                SeatAllocation allocation = new SeatAllocation();
                allocation.setBookingPassengerId(passenger.getId());
                allocation.setTrainRunId(trainRunId);
                allocation.setBerthId(berth.getId());
                allocation.setAllocationType(AllocationType.CONFIRMED);
                allocation.setRacPosition(null);
                allocation.setFromSequence(sourceSequence);
                allocation.setToSequence(destinationSequence);
                allocation.setStatus(AllocationStatus.ACTIVE);

                allocations.add(allocation);
                berthIdx++;
            }
        }
        return allocations;
    }

    private List<SeatAllocation> createRacAllocations(List<BookingPassenger> passengers, Map<Long, List<Integer>> availableRacPositions, Long trainRunId, int sourceSequence, int destinationSequence, List<SeatAllocation> confirmedAllocations) throws SQLException {

        if (passengers == null) throw new IllegalArgumentException("Passengers cannot be null");
        if (availableRacPositions == null) throw new IllegalArgumentException("Available RAC positions cannot be null");
        if (confirmedAllocations == null) throw new IllegalArgumentException("Confirmed allocations cannot be null");
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (sourceSequence <= 0 || destinationSequence <= sourceSequence) throw new IllegalArgumentException("Invalid journey sequences");

        List<SeatAllocation> allocations = new ArrayList<>();
        Set<Long> confirmedBerthIds = new HashSet<>();

        for (SeatAllocation confirmed : confirmedAllocations) {
            if (confirmed == null || confirmed.getBerthId() == null) throw new IllegalArgumentException("Invalid confirmed allocation");
            confirmedBerthIds.add(confirmed.getBerthId());
        }

        Map<Long, List<Integer>> remainingRacPositions = new LinkedHashMap<>();

        for (Map.Entry<Long, List<Integer>> entry : availableRacPositions.entrySet()) {

            Long berthId = entry.getKey();
            List<Integer> positions = entry.getValue();

            if (berthId == null || berthId <= 0) throw new IllegalArgumentException("Invalid RAC berth ID");
            if (positions == null) throw new IllegalArgumentException("RAC positions cannot be null");

            if (confirmedBerthIds.contains(berthId)) continue;

            remainingRacPositions.put(berthId, new ArrayList<>(positions));
        }

        for (BookingPassenger passenger : passengers) {
            if (passenger == null) throw new IllegalArgumentException("Passenger cannot be null");

            if (passenger.getReservationStatus() == BookingPassengerStatus.RAC) {
                boolean allocated = false;
                for (Map.Entry<Long, List<Integer>> entry : remainingRacPositions.entrySet()) {
                    Long berthId = entry.getKey();
                    List<Integer> positions = entry.getValue();
                    if (positions.isEmpty()) continue;

                    Integer racPosition = positions.remove(0);
                    if (racPosition == null || racPosition <= 0) throw new IllegalArgumentException("Invalid RAC position");

                    SeatAllocation allocation = new SeatAllocation();
                    allocation.setBookingPassengerId(passenger.getId());
                    allocation.setTrainRunId(trainRunId);
                    allocation.setBerthId(berthId);
                    allocation.setAllocationType(AllocationType.RAC);
                    allocation.setRacPosition(racPosition);
                    allocation.setFromSequence(sourceSequence);
                    allocation.setToSequence(destinationSequence);
                    allocation.setStatus(AllocationStatus.ACTIVE);

                    allocations.add(allocation);
                    allocated = true;
                    break;
                }

                if (!allocated) throw new SQLException("Not enough available RAC positions");
            }
        }
        return allocations;
    }

    private int countAvailableRacPositions(Map<Long, List<Integer>> availableRacPositions, List<Berth> availableBerths, int confirmedPassengers) {
        Set<Long> confirmedBerthIds = new HashSet<>();
        for (int i = 0; i < confirmedPassengers; i++) {
            confirmedBerthIds.add(availableBerths.get(i).getId());
        }

        int count = 0;
        for (Map.Entry<Long, List<Integer>> entry : availableRacPositions.entrySet()) {
            if (confirmedBerthIds.contains(entry.getKey())) continue;
            count += entry.getValue().size();
        }
        return count;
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

    public List<Booking> getAllBookings() {
        sessionManager.requireAdmin();

        try (Connection connection = transactionManager.begin()) {
            try {
                List<Booking> bookings = bookingDAO.findAllBookings(connection);
                transactionManager.commit(connection);
                return bookings;
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw e;
            }
        }
        catch (SQLException e) {
            logger.error("Failed to retrieve all bookings.", e);
            throw new RuntimeException("Unable to retrieve bookings.", e);
        }
    }

    public List<Booking> getBookingsByTrainId(Long trainId) {
        sessionManager.requireAdmin();

        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID.");

        try (Connection connection = transactionManager.begin()) {
            try {
                List<Booking> bookings = bookingDAO.findBookingsByTrainId(connection, trainId);
                transactionManager.commit(connection);
                return bookings;
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;
            }
        }
        catch (SQLException e) {
            logger.error("Failed to retrieve bookings for train {}", trainId, e);
            throw new RuntimeException("Unable to retrieve bookings for train.", e);
        }
    }

    public Booking getBookingById(Long bookingId) {
        sessionManager.requireAdmin();

        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID.");

        try (Connection connection = transactionManager.begin()) {
            try {
                Booking booking = bookingDAO.findById(connection, bookingId);
                transactionManager.commit(connection);
                return booking;
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        }
        catch (SQLException e) {
            logger.error("Failed to retrieve booking {}", bookingId, e);
            throw new RuntimeException("Unable to retrieve booking.", e);
        }
    }

    public Booking getBookingByPnr(String pnr) {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Please login to view your bookings.");
        if (pnr == null || pnr.isBlank()) throw new IllegalArgumentException("PNR cannot be empty.");

        pnr = pnr.trim().toUpperCase();

        try (Connection connection = transactionManager.begin()) {
            try {
                Booking booking = bookingDAO.findBookingByPnrAndUserId(connection, pnr, userId);
                transactionManager.commit(connection);
                return booking;
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        }
        catch (SQLException e) {
            logger.error("Failed to retrieve booking using PNR for user {}", userId, e);
            throw new RuntimeException("Unable to retrieve booking.", e);
        }
    }

    private BookingPassengerResponseDTO createPassengerResponse(Connection connection, BookingPassenger passenger) throws SQLException {
        SeatAllocationResponseDTO allocation = seatAllocationDAO.findActiveAllocationDetails(connection, passenger.getId());

        String coachNumber = allocation != null ? allocation.getCoachNumber() : null;
        Integer berthNumber = allocation != null ? allocation.getBerthNumber() : null;
        Integer racPosition = allocation != null ? allocation.getRacPosition() : null;

        return new BookingPassengerResponseDTO(passenger.getId(),passenger.getPassengerProfileId(),passenger.getPassengerName(),passenger.getPassengerAge(),passenger.getPassengerGender(),passenger.getReservationStatus(),coachNumber,berthNumber,racPosition);
    }
}