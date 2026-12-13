package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.railx.dao.SeatAllocationDAO;
import com.railx.model.Berth;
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
}