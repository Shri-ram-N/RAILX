package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.TrainDAO;
import com.railx.dto.SeatAvailabilityDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.Train;
import com.railx.model.enums.TrainRunStatus;
import com.railx.model.enums.TrainStatus;
import com.railx.model.enums.TrainType;
import com.railx.model.enums.TravelClass;

public class MySQLTrainDAO implements TrainDAO {

    private static final String SEARCH_TRAINS_SQL = "select tr.train_run_id, t.train_number, t.train_name, s.station_code as source, s.station_name as source_station_name, s1.station_code as destination, s1.station_name as destination_station_name, tr.journey_date, ts.departure_time, ts1.arrival_time, ts.day_offset as departure_day_offset, ts1.day_offset as arrival_day_offset, tr.status, t.train_type as train_type from train_stops ts join train_stops ts1 on ts.train_run_id = ts1.train_run_id join train_runs tr on tr.train_run_id = ts.train_run_id join trains t on t.id = tr.train_id join stations s on ts.station_id = s.station_id join stations s1 on s1.station_id = ts1.station_id where ts.stop_sequence < ts1.stop_sequence and s.station_code = ? and s1.station_code = ? and tr.journey_date = ? and tr.status = 'SCHEDULED' and t.status = 'ACTIVE'";

    private static final String GET_TRAIN_ROUTE_SQL = "select ts.id, s.station_code, s.station_name, ts.stop_sequence, ts.arrival_time, ts.departure_time, ts.day_offset from train_stops ts join stations s on ts.station_id = s.station_id where ts.train_run_id = ? order by ts.stop_sequence";

    private static final String GET_TRAIN_RUN_DETAILS_SQL = "select tr.train_run_id, t.train_number, t.train_name, t.train_type, tr.journey_date, s.station_code as source_station_code, s.station_name as source_station_name, s1.station_code as destination_station_code, s1.station_name as destination_station_name, tr.departure_datetime, tr.arrival_datetime, tr.status from train_runs tr join trains t on tr.train_id = t.id join stations s on tr.source_station_id = s.station_id join stations s1 on tr.destination_station_id = s1.station_id where tr.train_run_id = ?";

    private static final String GET_AVAILABLE_CLASSES = "select distinct c.class_type from coaches c join train_runs tr on tr.train_id = c.train_id where tr.train_run_id = ? and tr.status = 'SCHEDULED' order by c.class_type";

    private static final String GET_SEAT_AVAILABILITY_SQL = """
        select
            a1.total_berths,
            a1.occupied_confirmed,
            a1.total_berths - a1.occupied_confirmed as available_confirmed,
            a1.total_rac_positions,
            a1.occupied_rac_positions,
            a1.total_rac_positions - a1.occupied_rac_positions as available_rac_positions
        from (
            select
                (
                    select count(*)
                    from coaches c
                    join berths b on b.coach_id = c.id
                    where c.train_id = tr.train_id
                      and c.class_type = ?
                ) as total_berths,

                (
                    select count(distinct sa.berth_id)
                    from seat_allocations sa
                    join berths b on b.id = sa.berth_id
                    join coaches c on c.id = b.coach_id
                    where sa.train_run_id = tr.train_run_id
                      and c.class_type = ?
                      and sa.allocation_type = 'CONFIRMED'
                      and sa.status = 'ACTIVE'
                      and sa.from_sequence < ?
                      and sa.to_sequence > ?
                ) as occupied_confirmed,

                (
                    select coalesce(sum(b.rac_capacity), 0)
                    from coaches c
                    join berths b on b.coach_id = c.id
                    where c.train_id = tr.train_id
                      and c.class_type = ?
                      and b.rac_eligible = true
                ) as total_rac_positions,

                (
                    select count(distinct sa.berth_id, sa.rac_position)
                    from seat_allocations sa
                    join berths b on b.id = sa.berth_id
                    join coaches c on c.id = b.coach_id
                    where sa.train_run_id = tr.train_run_id
                      and c.class_type = ?
                      and sa.allocation_type = 'RAC'
                      and sa.status = 'ACTIVE'
                      and sa.from_sequence < ?
                      and sa.to_sequence > ?
                ) as occupied_rac_positions

            from train_runs tr
            where tr.train_run_id = ?
              and tr.status = 'SCHEDULED'
        ) as a1
        """;

    private static final String VALIDATE_JOURNEY_STOPS_SQL = """
        select exists(
            select 1
            from train_stops src
            join train_stops dest
                on src.train_run_id = dest.train_run_id
            join train_runs tr
                on src.train_run_id = tr.train_run_id
            where src.stop_sequence < dest.stop_sequence
              and tr.status = 'SCHEDULED'
              and tr.train_run_id = ?
              and src.id = ?
              and dest.id = ?
        )
        """;

    private static final String CREATE_TRAIN_SQL = "insert into trains (train_number, train_name, train_type, status) values (?, ?, ?, ?)";

    private static final String UPDATE_TRAIN_SQL = "update trains set train_number = ?, train_name = ?, train_type = ? where id = ?";

    private static final String FIND_TRAIN_BY_ID_SQL = "select id, train_number, train_name, train_type, status from trains where id = ?";

    private static final String FIND_ALL_TRAINS_SQL = "select id, train_number, train_name, train_type, status from trains order by id";

    private static final String UPDATE_TRAIN_STATUS_SQL = "update trains set status = ? where id = ?";

    @Override
    public List<TrainSearchResponseDTO> searchTrains(Connection connection, TrainSearchRequestDTO request) throws SQLException {
        List<TrainSearchResponseDTO> list = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(SEARCH_TRAINS_SQL)) {
            ps.setString(1, request.getSourceStationCode());
            ps.setString(2, request.getDestinationStationCode());
            ps.setDate(3, java.sql.Date.valueOf(request.getJourneyDate()));

            try(ResultSet rs = ps.executeQuery()){
                while(rs.next()){
                    LocalDate journeyDate = rs.getDate("journey_date").toLocalDate();
                    LocalTime departureTime = rs.getTime("departure_time").toLocalTime();
                    LocalTime arrivalTime = rs.getTime("arrival_time").toLocalTime();
                    int departureDayOffset = rs.getInt("departure_day_offset");
                    int arrivalDayOffset = rs.getInt("arrival_day_offset");
                    LocalDateTime departureDatetime = LocalDateTime.of(journeyDate.plusDays(departureDayOffset), departureTime);
                    LocalDateTime arrivalDatetime = LocalDateTime.of(journeyDate.plusDays(arrivalDayOffset), arrivalTime);

                    TrainSearchResponseDTO train = new TrainSearchResponseDTO(rs.getLong("train_run_id"), rs.getString("train_number"), rs.getString("train_name"), TrainType.valueOf(rs.getString("train_type")), journeyDate, rs.getString("source"), rs.getString("source_station_name"), rs.getString("destination"), rs.getString("destination_station_name"), departureDatetime, arrivalDatetime, TrainRunStatus.valueOf(rs.getString("status")));

                    list.add(train);
                }
            }   
        }
        return list;
    }

    @Override
    public List<TrainRouteStopDTO> getTrainRoute(Connection connection, Long trainRunId) throws SQLException {
        List<TrainRouteStopDTO> route = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(GET_TRAIN_ROUTE_SQL)) {
            ps.setLong(1, trainRunId);
            try(ResultSet rs = ps.executeQuery()){
                while(rs.next()){
                    Time arrivalSqlTime = rs.getTime("arrival_time");
                    Time departureSqlTime = rs.getTime("departure_time");
                    LocalTime arrivalTime = arrivalSqlTime != null? arrivalSqlTime.toLocalTime(): null;
                    LocalTime departureTime = departureSqlTime != null? departureSqlTime.toLocalTime(): null;
                    TrainRouteStopDTO stop = new TrainRouteStopDTO(rs.getLong("id"),rs.getString("station_code"),rs.getString("station_name"),rs.getInt("stop_sequence"),arrivalTime,departureTime,rs.getInt("day_offset"));
                    route.add(stop);
                }
            }   
            return route;
        }
    }

    @Override
    public TrainSearchResponseDTO getTrainRunDetails(Connection connection, Long trainRunId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(GET_TRAIN_RUN_DETAILS_SQL)) {
            ps.setLong(1, trainRunId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new TrainSearchResponseDTO(rs.getLong("train_run_id"),rs.getString("train_number"),rs.getString("train_name"),TrainType.valueOf(rs.getString("train_type")),rs.getDate("journey_date").toLocalDate(),rs.getString("source_station_code"),rs.getString("source_station_name"),rs.getString("destination_station_code"),rs.getString("destination_station_name"),rs.getTimestamp("departure_datetime").toLocalDateTime(),rs.getTimestamp("arrival_datetime").toLocalDateTime(),TrainRunStatus.valueOf(rs.getString("status")));
                }
                return null;
            }
        }
    }

    @Override
    public List<TravelClass> getAvailableClasses(Connection connection, Long trainRunId) throws SQLException {
        List<TravelClass> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(GET_AVAILABLE_CLASSES)) {
            ps.setLong(1, trainRunId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(TravelClass.valueOf(rs.getString("class_type")));
                }
            }
        }
        return list;
    }

    @Override
    public SeatAvailabilityDTO getSeatAvailability(Connection connection, Long trainRunId, TravelClass travelClass, int sourceSequence, int destinationSequence) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(GET_SEAT_AVAILABILITY_SQL)) {
            ps.setString(1, travelClass.name());
            ps.setString(2, travelClass.name());
            ps.setInt(3, destinationSequence);
            ps.setInt(4, sourceSequence);
            ps.setString(5, travelClass.name());
            ps.setString(6, travelClass.name());
            ps.setInt(7, destinationSequence);
            ps.setInt(8, sourceSequence);
            ps.setLong(9, trainRunId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SeatAvailabilityDTO(rs.getInt("total_berths"), rs.getInt("occupied_confirmed"),rs.getInt("available_confirmed"),rs.getInt("total_rac_positions"),rs.getInt("occupied_rac_positions"),rs.getInt("available_rac_positions"));
                }
                return null;
            }
        }
    }

    @Override
    public boolean validateJourneyStops(Connection connection, Long trainRunId, Long sourceStopId, Long destinationStopId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(VALIDATE_JOURNEY_STOPS_SQL)) {
            ps.setLong(1, trainRunId);
            ps.setLong(2, sourceStopId);
            ps.setLong(3, destinationStopId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean(1);
                return false;
            }
        }
    }

    @Override
    public Long createTrain(Connection connection, Train train) throws SQLException {
        if (train == null) throw new IllegalArgumentException("Train cannot be null");
        if (train.getTrainNumber() == null || train.getTrainNumber().isBlank()) throw new IllegalArgumentException("Train number is required");
        if (train.getTrainName() == null || train.getTrainName().isBlank()) throw new IllegalArgumentException("Train name is required");
        if (train.getStatus() == null) throw new IllegalArgumentException("Train status is required");

        try (PreparedStatement ps = connection.prepareStatement(CREATE_TRAIN_SQL, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, train.getTrainNumber());
            ps.setString(2, train.getTrainName());

            if (train.getTrainType() != null) ps.setString(3, train.getTrainType().name());
            else ps.setNull(3, Types.VARCHAR);
            ps.setString(4, train.getStatus().name());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) throw new SQLException("Creating train failed");
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Creating train failed, no ID returned");
    }

    @Override
    public int updateTrain(Connection connection, Train train) throws SQLException {
        if (train == null || train.getId() == null || train.getId() <= 0) throw new IllegalArgumentException("Invalid train");
        if (train.getTrainNumber() == null || train.getTrainNumber().isBlank()) throw new IllegalArgumentException("Train number is required");
        if (train.getTrainName() == null || train.getTrainName().isBlank()) throw new IllegalArgumentException("Train name is required");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_TRAIN_SQL)) {
            ps.setString(1, train.getTrainNumber());
            ps.setString(2, train.getTrainName());

            if (train.getTrainType() != null) ps.setString(3, train.getTrainType().name());
            else ps.setNull(3, Types.VARCHAR);
            ps.setLong(4, train.getId());
            return ps.executeUpdate();
        }
    }

    @Override
    public Train findTrainById(Connection connection, Long trainId) throws SQLException {
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_TRAIN_BY_ID_SQL)) {
            ps.setLong(1, trainId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapTrain(rs);
            }
        }
        return null;
    }

    @Override
    public List<Train> findAllTrains(Connection connection) throws SQLException {
        List<Train> trains = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_TRAINS_SQL);
            ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                trains.add(mapTrain(rs));
            }
        }
        return trains;
    }

    @Override
    public int updateTrainStatus(Connection connection, Long trainId, TrainStatus status) throws SQLException {
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");
        if (status == null) throw new IllegalArgumentException("Train status cannot be null");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_TRAIN_STATUS_SQL)) {
            ps.setString(1, status.name());
            ps.setLong(2, trainId);
            return ps.executeUpdate();
        }
    }

    private Train mapTrain(ResultSet rs) throws SQLException {
        String trainType = rs.getString("train_type");
        return new Train(rs.getLong("id"),rs.getString("train_number"),rs.getString("train_name"), trainType != null ? TrainType.valueOf(trainType) : null,TrainStatus.valueOf(rs.getString("status")));
    }
}
