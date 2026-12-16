package com.railx.service.reservation;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.SeatAllocationDAO;
import com.railx.model.Booking;
import com.railx.model.BookingPassenger;
import com.railx.model.SeatAllocation;
import com.railx.model.enums.AllocationStatus;
import com.railx.model.enums.AllocationType;
import com.railx.model.enums.BookingPassengerStatus;

public class ReservationPromotionService {
    private static final Logger logger = LoggerFactory.getLogger(ReservationPromotionService.class);
    private final BookingPassengerDAO bookingPassengerDAO;
    private final SeatAllocationDAO seatAllocationDAO;

    public ReservationPromotionService(BookingPassengerDAO bookingPassengerDAO, SeatAllocationDAO seatAllocationDAO) {
        this.bookingPassengerDAO = bookingPassengerDAO;
        this.seatAllocationDAO = seatAllocationDAO;
    }

    public void promoteRacToConfirmed(Connection connection, Booking booking, SeatAllocation releasedAllocation) throws SQLException {
        if (releasedAllocation == null) throw new IllegalArgumentException("Released allocation cannot be null");

        BookingPassenger racPassenger = bookingPassengerDAO.findFirstRacPassenger(connection, booking.getTrainRunId(), booking.getTravelClass(),releasedAllocation.getFromSequence(), releasedAllocation.getToSequence());

        if (racPassenger == null) {
            logger.info("No RAC passenger available for promotion in run {}", booking.getTrainRunId());
            return;
        }

        SeatAllocation racAllocation = seatAllocationDAO.findActiveAllocation(connection, racPassenger.getId());
        if (racAllocation == null || racAllocation.getAllocationType() != AllocationType.RAC) {
            throw new IllegalStateException("Valid RAC allocation not found for passenger " + racPassenger.getId());
        }

        int updatedAllocation = seatAllocationDAO.updateAllocation(connection, racAllocation.getId(), releasedAllocation.getBerthId(), AllocationType.CONFIRMED, null);
        if (updatedAllocation != 1) throw new SQLException("Failed to promote RAC allocation");

        int updatedPassenger = bookingPassengerDAO.updateReservationStatus(connection, racPassenger.getId(), BookingPassengerStatus.CONFIRMED, null);
        if (updatedPassenger != 1) throw new SQLException("Failed to promote RAC passenger");
        logger.info("RAC passenger {} promoted to CONFIRMED", racPassenger.getId());
    }

    public void promoteWaitlistedToRac(Connection connection, Booking booking, SeatAllocation releasedAllocation) throws SQLException {
        if (releasedAllocation == null) throw new IllegalArgumentException("Released allocation cannot be null");

        BookingPassenger waitlistedPassenger = bookingPassengerDAO.findFirstWaitlistedPassenger(connection, booking.getTrainRunId(), booking.getTravelClass(),releasedAllocation.getFromSequence(), releasedAllocation.getToSequence());
        if (waitlistedPassenger == null) {
            logger.info("No waitlisted passenger available for promotion in run {}", booking.getTrainRunId());
            return;
        }

        Map<Long, List<Integer>> availablePositions = seatAllocationDAO.findAvailableRacPositions(connection, booking.getTrainRunId(), booking.getTravelClass(),releasedAllocation.getFromSequence(), releasedAllocation.getToSequence());

        if (availablePositions.isEmpty()) {
            logger.info("No RAC positions available for passenger {}", waitlistedPassenger.getId());
            return;
        }

        Map.Entry<Long, List<Integer>> firstEntry = availablePositions.entrySet().iterator().next();
        Long berthId = firstEntry.getKey();
        Integer racPosition = firstEntry.getValue().get(0);

        SeatAllocation newAllocation = new SeatAllocation(null, waitlistedPassenger.getId(), booking.getTrainRunId(), berthId,releasedAllocation.getFromSequence(), releasedAllocation.getToSequence(),AllocationType.RAC, racPosition, AllocationStatus.ACTIVE);

        int inserted = seatAllocationDAO.insertSeatAllocations(connection, List.of(newAllocation));
        if (inserted != 1) throw new SQLException("Failed to create RAC allocation");

        int updatedPassenger = bookingPassengerDAO.updateReservationStatus(connection, waitlistedPassenger.getId(), BookingPassengerStatus.RAC, null);
        if (updatedPassenger != 1) throw new SQLException("Failed to promote waitlisted passenger");
        logger.info("Waitlisted passenger {} promoted to RAC. Berth: {}, Position: {}", waitlistedPassenger.getId(), berthId, racPosition);
    }
}
