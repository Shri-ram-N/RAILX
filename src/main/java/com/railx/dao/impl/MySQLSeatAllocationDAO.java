package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.railx.dao.SeatAllocationDAO;
import com.railx.dto.SeatAllocationResponseDTO;
import com.railx.model.Berth;
import com.railx.model.SeatAllocation;
import com.railx.model.enums.AllocationStatus;
import com.railx.model.enums.AllocationType;
import com.railx.model.enums.BerthType;
import com.railx.model.enums.TravelClass;

public class MySQLSeatAllocationDAO implements SeatAllocationDAO{

    private static final String FIND_AVAILABLE_CONFIRMED_BERTHS = """
        select b.id, b.coach_id, b.berth_number, b.berth_type, b.rac_eligible, b.rac_capacity
        from train_runs tr
        join coaches c on c.train_id = tr.train_id
        join berths b on b.coach_id = c.id
        where tr.train_run_id = ?
        and tr.status = 'SCHEDULED'
        and c.class_type = ?
        and b.rac_eligible = false
        and not exists (select 1
        from seat_allocations sa
        where sa.train_run_id = tr.train_run_id and sa.berth_id = b.id and sa.status = 'ACTIVE' and sa.from_sequence < ? and sa.to_sequence > ?)
        order by c.coach_number, b.berth_number, b.id
        for update
        """;

    private static final String FIND_RAC_ELIGIBLE_BERTHS = """
        select b.id, b.rac_capacity, c.coach_number, b.berth_number, b.berth_type
        from train_runs tr
        join coaches c on c.train_id = tr.train_id
        join berths b on b.coach_id = c.id
        where tr.train_run_id = ?
        and tr.status = 'SCHEDULED'
        and c.class_type = ?
        and b.rac_eligible = true
        and b.rac_capacity > 0
        order by c.coach_number, b.berth_number, b.id
        for update
        """;

    private static final String FIND_EXISTING_RAC_ALLOCATIONS = """
        select sa.berth_id, sa.allocation_type, sa.rac_position
        from seat_allocations sa
        join berths b on b.id = sa.berth_id
        join coaches c on c.id = b.coach_id
        where sa.train_run_id = ?
        and c.class_type = ?
        and sa.status = 'ACTIVE'
        and sa.from_sequence < ?
        and sa.to_sequence > ?
        """;

    private static final String INSERT_SEAT_ALLOCATIONS = "insert into seat_allocations (booking_passenger_id, train_run_id, berth_id, allocation_type,rac_position, from_sequence, to_sequence, status) values (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String FIND_ACTIVE_ALLOCATION = "select * from seat_allocations where booking_passenger_id = ? and status = 'ACTIVE'";

    private static final String CANCEL_ACTIVE_ALLOCATION = "update seat_allocations set status = 'CANCELLED' where booking_passenger_id = ? and status = 'ACTIVE'";

    private static final String UPDATE_ALLOCATION = "update seat_allocations set berth_id = ?, allocation_type = ?, rac_position = ? where id = ? and status = 'ACTIVE'";

    private static final String CANCEL_ACTIVE_ALLOCATIONS_FOR_BOOKING = "update seat_allocations sa join booking_passengers bp on bp.id = sa.booking_passenger_id set sa.status = 'CANCELLED' where bp.booking_id = ? and sa.status = 'ACTIVE'";

    private static final String FIND_ACTIVE_ALLOCATION_DETAILS = """
        select c.coach_number, b.berth_number, sa.allocation_type, sa.rac_position
        from seat_allocations sa
        join berths b on b.id = sa.berth_id
        join coaches c on c.id = b.coach_id
        where sa.booking_passenger_id = ?
        and sa.status = 'ACTIVE'
        """;

    @Override
    public List<Berth> findAvailableConfirmedBerths(Connection connection, Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) throws SQLException {

        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");
        if (sourceSequence <= 0 || destinationSequence <= sourceSequence) throw new IllegalArgumentException("Invalid journey sequences");

        List<Berth> availableBerths = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_AVAILABLE_CONFIRMED_BERTHS)) {
            ps.setLong(1, trainRunId);
            ps.setString(2, travelClass.name());
            ps.setInt(3, destinationSequence);
            ps.setInt(4, sourceSequence);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Berth berth = new Berth();
                    berth.setId(rs.getLong("id"));
                    berth.setCoachId(rs.getLong("coach_id"));
                    berth.setBerthNumber(rs.getInt("berth_number"));
                    berth.setBerthType(BerthType.valueOf(rs.getString("berth_type")));
                    berth.setRacEligible(rs.getBoolean("rac_eligible"));
                    berth.setRacCapacity(rs.getInt("rac_capacity"));
                    availableBerths.add(berth);
                }
            }
        }
        return availableBerths;
    }

    @Override
    public Map<Long, List<Integer>> findAvailableRacPositions(Connection connection, Long trainRunId,TravelClass travelClass,int sourceSequence, int destinationSequence) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");
        if (sourceSequence <= 0 || destinationSequence <= sourceSequence) throw new IllegalArgumentException("Invalid journey sequences");

        Map<Long, Integer> berthCapacities = new LinkedHashMap<>();
        Map<Long, Set<Integer>> occupiedRacPositions = new HashMap<>();
        Set<Long> occupiedConfirmedBerths = new HashSet<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_RAC_ELIGIBLE_BERTHS)) {
            ps.setLong(1, trainRunId);
            ps.setString(2, travelClass.name());

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    berthCapacities.put(rs.getLong("id"),rs.getInt("rac_capacity"));
                }
            }
        }

        if (berthCapacities.isEmpty()) return new LinkedHashMap<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_EXISTING_RAC_ALLOCATIONS)) {

            ps.setLong(1, trainRunId);
            ps.setString(2, travelClass.name());
            ps.setInt(3, destinationSequence);
            ps.setInt(4, sourceSequence);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Long berthId = rs.getLong("berth_id");

                    if (!berthCapacities.containsKey(berthId)) continue;

                    String allocationType = rs.getString("allocation_type");

                    if ("CONFIRMED".equals(allocationType)) occupiedConfirmedBerths.add(berthId);
                    else if ("RAC".equals(allocationType)) {
                        int racPosition = rs.getInt("rac_position");
                        if (!rs.wasNull()) occupiedRacPositions.computeIfAbsent(berthId, key -> new HashSet<>()).add(racPosition);
                    }
                }
            }
        }

        Map<Long, List<Integer>> availablePositions = new LinkedHashMap<>();

        for (Map.Entry<Long, Integer> entry : berthCapacities.entrySet()) {
            Long berthId = entry.getKey();
            int capacity = entry.getValue();
            if (occupiedConfirmedBerths.contains(berthId)) continue;
            Set<Integer> occupied = occupiedRacPositions.getOrDefault(berthId,Collections.emptySet());
            List<Integer> available = new ArrayList<>();

            for (int position = 1; position <= capacity; position++) {
                if (!occupied.contains(position)) available.add(position);
            }

            if (!available.isEmpty()) availablePositions.put(berthId, available);
        }
        return availablePositions;
    }

    @Override
    public int insertSeatAllocations(Connection connection, List<SeatAllocation> allocations) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (allocations == null || allocations.isEmpty()) throw new IllegalArgumentException("At least one seat allocation is required");

        try (PreparedStatement ps = connection.prepareStatement(INSERT_SEAT_ALLOCATIONS)) {
            for (SeatAllocation allocation : allocations) {

                if (allocation == null) throw new IllegalArgumentException("Seat allocation cannot be null");
                if (allocation.getBookingPassengerId() == null || allocation.getBookingPassengerId() <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");
                if (allocation.getTrainRunId() == null || allocation.getTrainRunId() <= 0) throw new IllegalArgumentException("Invalid train run ID");
                if (allocation.getBerthId() == null || allocation.getBerthId() <= 0) throw new IllegalArgumentException("Invalid berth ID");
                if (allocation.getAllocationType() == null) throw new IllegalArgumentException("Allocation type cannot be null");
                if (allocation.getStatus() == null) throw new IllegalArgumentException("Allocation status cannot be null");
                if (allocation.getFromSequence() == null || allocation.getToSequence() == null || allocation.getFromSequence() <= 0|| allocation.getToSequence() <= allocation.getFromSequence()) throw new IllegalArgumentException("Invalid allocation journey sequences");
                if (allocation.getAllocationType() == AllocationType.CONFIRMED && allocation.getRacPosition() != null) throw new IllegalArgumentException("Confirmed allocation cannot have a RAC position");
                if (allocation.getAllocationType() == AllocationType.RAC && (allocation.getRacPosition() == null || allocation.getRacPosition() <= 0)) throw new IllegalArgumentException("RAC allocation requires a valid RAC position");

                ps.setLong(1, allocation.getBookingPassengerId());
                ps.setLong(2, allocation.getTrainRunId());
                ps.setLong(3, allocation.getBerthId());
                ps.setString(4, allocation.getAllocationType().name());

                if (allocation.getRacPosition() == null) ps.setNull(5, java.sql.Types.INTEGER);
                else ps.setInt(5, allocation.getRacPosition());

                ps.setInt(6, allocation.getFromSequence());
                ps.setInt(7, allocation.getToSequence());
                ps.setString(8, allocation.getStatus().name());
                ps.addBatch();
            }

            int[] results = ps.executeBatch();
            int insertedCount = 0;

            for (int result : results) {
                if (result == Statement.EXECUTE_FAILED) throw new SQLException("Failed to insert seat allocation");
                insertedCount++;
            }
            return insertedCount;
        }
    }

    @Override
    public SeatAllocation findActiveAllocation(Connection connection, Long bookingPassengerId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingPassengerId == null || bookingPassengerId <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_ACTIVE_ALLOCATION)) {
            ps.setLong(1, bookingPassengerId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    SeatAllocation allocation = new SeatAllocation();

                    allocation.setId(rs.getLong("id"));
                    allocation.setBookingPassengerId(rs.getLong("booking_passenger_id"));
                    allocation.setTrainRunId(rs.getLong("train_run_id"));
                    allocation.setBerthId(rs.getLong("berth_id"));
                    allocation.setAllocationType(AllocationType.valueOf(rs.getString("allocation_type")));

                    int racPosition = rs.getInt("rac_position");
                    allocation.setRacPosition(rs.wasNull() ? null : racPosition);

                    allocation.setFromSequence(rs.getInt("from_sequence"));
                    allocation.setToSequence(rs.getInt("to_sequence"));
                    allocation.setStatus(AllocationStatus.valueOf(rs.getString("status")));

                    return allocation;
                }

                return null;
            }
        }
    }

    @Override
    public int cancelActiveAllocation(Connection connection, Long bookingPassengerId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingPassengerId == null || bookingPassengerId <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");

        try (PreparedStatement ps = connection.prepareStatement(CANCEL_ACTIVE_ALLOCATION)) {
            ps.setLong(1, bookingPassengerId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateAllocation(Connection connection, Long allocationId, Long berthId, AllocationType allocationType, Integer racPosition) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (allocationId == null || allocationId <= 0) throw new IllegalArgumentException("Invalid allocation ID");
        if (berthId == null || berthId <= 0) throw new IllegalArgumentException("Invalid berth ID");
        if (allocationType == null) throw new IllegalArgumentException("Allocation type cannot be null");
        if (allocationType == AllocationType.CONFIRMED && racPosition != null) throw new IllegalArgumentException("Confirmed allocation cannot have a RAC position");
        if (allocationType == AllocationType.RAC && (racPosition == null || racPosition <= 0)) throw new IllegalArgumentException("RAC allocation requires a valid RAC position");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_ALLOCATION)) {
            ps.setLong(1, berthId);
            ps.setString(2, allocationType.name());

            if (racPosition == null) ps.setNull(3, java.sql.Types.INTEGER);
            else ps.setInt(3, racPosition);
            ps.setLong(4, allocationId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int cancelActiveAllocationsForBooking(Connection connection, Long bookingId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingId == null || bookingId <= 0) throw new IllegalArgumentException("Invalid booking ID");

        try (PreparedStatement ps = connection.prepareStatement(CANCEL_ACTIVE_ALLOCATIONS_FOR_BOOKING)) {
            ps.setLong(1, bookingId);
            return ps.executeUpdate();
        }
    }

    @Override
    public SeatAllocationResponseDTO findActiveAllocationDetails(Connection connection, Long bookingPassengerId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (bookingPassengerId == null || bookingPassengerId <= 0) throw new IllegalArgumentException("Invalid booking passenger ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_ACTIVE_ALLOCATION_DETAILS)) {

            ps.setLong(1, bookingPassengerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    int racPosition = rs.getInt("rac_position");
                    Integer position = rs.wasNull() ? null : racPosition;

                    return new SeatAllocationResponseDTO(
                        rs.getString("coach_number"),
                        rs.getInt("berth_number"),
                        AllocationType.valueOf(rs.getString("allocation_type")),
                        position
                    );
                }

                return null;
            }
        }
    }
}