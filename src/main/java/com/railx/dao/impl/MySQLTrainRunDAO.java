package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.List;

import com.railx.dao.TrainRunDAO;
import com.railx.model.TrainRun;
import com.railx.model.TrainStop;
import com.railx.model.enums.TrainRunStatus;

public class MySQLTrainRunDAO implements TrainRunDAO {

    private static final String CREATE_TRAIN_RUN_SQL = "insert into train_runs (train_id, journey_date, arrival_datetime, departure_datetime, status, source_station_id, destination_station_id) values (?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_TRAIN_RUN_SQL = "update train_runs set journey_date = ?, arrival_datetime = ?, departure_datetime = ?, source_station_id = ?, destination_station_id = ? where train_run_id = ?";

    private static final String ADD_ROUTE_STOP_SQL = "insert into train_stops (train_run_id, station_id, stop_sequence, arrival_time, departure_time, day_offset) values (?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_TRAIN_RUN_STATUS_SQL = "update train_runs set status = ? where train_run_id = ?";

    private static final String FIND_TRAIN_RUN_BY_ID_SQL = "select train_run_id, train_id, journey_date, arrival_datetime, departure_datetime, status, source_station_id, destination_station_id from train_runs where train_run_id = ?";

    private static final String FIND_ALL_TRAIN_RUNS_SQL = "select train_run_id, train_id, journey_date, arrival_datetime, departure_datetime, status, source_station_id, destination_station_id from train_runs order by journey_date, departure_datetime";

    @Override
    public Long createTrainRun(Connection connection, TrainRun trainRun) throws SQLException {
        if (trainRun == null || trainRun.getTrainId() == null || trainRun.getJourneyDate() == null || trainRun.getArrivalDatetime() == null || trainRun.getDepartureDatetime() == null || trainRun.getSourceStationId() == null || trainRun.getDestinationStationId() == null) throw new IllegalArgumentException("Valid train run details are required.");

        try (PreparedStatement ps = connection.prepareStatement(CREATE_TRAIN_RUN_SQL, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, trainRun.getTrainId());
            ps.setDate(2, java.sql.Date.valueOf(trainRun.getJourneyDate()));
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(trainRun.getArrivalDatetime()));
            ps.setTimestamp(4, java.sql.Timestamp.valueOf(trainRun.getDepartureDatetime()));
            ps.setString(5, trainRun.getStatus() == null ? TrainRunStatus.SCHEDULED.name() : trainRun.getStatus().name());
            ps.setLong(6, trainRun.getSourceStationId());
            ps.setLong(7, trainRun.getDestinationStationId());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }

        throw new SQLException("Train run creation failed. Generated ID was not returned.");
    }

    @Override
    public int updateTrainRun(Connection connection, TrainRun trainRun) throws SQLException {
        if (trainRun == null || trainRun.getTrainRunId() == null || trainRun.getJourneyDate() == null || trainRun.getArrivalDatetime() == null || trainRun.getDepartureDatetime() == null || trainRun.getSourceStationId() == null || trainRun.getDestinationStationId() == null) throw new IllegalArgumentException("Valid train run details are required.");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_TRAIN_RUN_SQL)) {

            ps.setDate(1, java.sql.Date.valueOf(trainRun.getJourneyDate()));
            ps.setTimestamp(2, java.sql.Timestamp.valueOf(trainRun.getArrivalDatetime()));
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(trainRun.getDepartureDatetime()));
            ps.setLong(4, trainRun.getSourceStationId());
            ps.setLong(5, trainRun.getDestinationStationId());
            ps.setLong(6, trainRun.getTrainRunId());

            return ps.executeUpdate();
        }
    }

    @Override
    public int addRouteStops(Connection connection, Long trainRunId, List<TrainStop> stops) throws SQLException {
        if (trainRunId == null || trainRunId <= 0 || stops == null || stops.isEmpty()) throw new IllegalArgumentException("Train run ID and route stops are required.");

        try (PreparedStatement ps = connection.prepareStatement(ADD_ROUTE_STOP_SQL)) {
            for (TrainStop stop : stops) {
                if (stop == null || stop.getStationId() == null || stop.getStationId() <= 0|| stop.getStopSequence() <= 0 || stop.getDayOffset() < 0) throw new IllegalArgumentException("Invalid route stop details.");

                ps.setLong(1, trainRunId);
                ps.setLong(2, stop.getStationId());
                ps.setInt(3, stop.getStopSequence());

                if (stop.getArrivalTime() == null) ps.setNull(4, Types.TIME);
                else ps.setTime(4, Time.valueOf(stop.getArrivalTime()));

                if (stop.getDepartureTime() == null) ps.setNull(5, Types.TIME);
                else ps.setTime(5, Time.valueOf(stop.getDepartureTime()));

                ps.setInt(6, stop.getDayOffset());
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            for (int result : results) {
                if (result == Statement.EXECUTE_FAILED) throw new SQLException("One or more route stops failed to insert.");
            }
            return results.length;
        }
    }

    @Override
    public int updateTrainRunStatus(Connection connection, Long trainRunId, TrainRunStatus status) throws SQLException {
        if (trainRunId == null || trainRunId <= 0 || status == null) throw new IllegalArgumentException("Valid train run ID and status are required.");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_TRAIN_RUN_STATUS_SQL)) {
            ps.setString(1, status.name());
            ps.setLong(2, trainRunId);
            return ps.executeUpdate();
        }
    }

    @Override
    public TrainRun findTrainRunById(Connection connection, Long trainRunId) throws SQLException {
        if (trainRunId == null || trainRunId <= 0) throw new IllegalArgumentException("Invalid train run ID.");

        try (PreparedStatement ps = connection.prepareStatement(FIND_TRAIN_RUN_BY_ID_SQL)) {
            ps.setLong(1, trainRunId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new TrainRun(rs.getLong("train_run_id"),rs.getLong("train_id"),rs.getDate("journey_date").toLocalDate(),rs.getTimestamp("arrival_datetime").toLocalDateTime(),rs.getTimestamp("departure_datetime").toLocalDateTime(),TrainRunStatus.valueOf(rs.getString("status")),rs.getLong("source_station_id"),rs.getLong("destination_station_id"));
            }
        }
        return null;
    }

    @Override
    public List<TrainRun> findAllTrainRuns(Connection connection) throws SQLException {
        List<TrainRun> trainRuns = new java.util.ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_TRAIN_RUNS_SQL);
            ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                TrainRun trainRun = new TrainRun(
                        rs.getLong("train_run_id"),
                        rs.getLong("train_id"),
                        rs.getDate("journey_date").toLocalDate(),
                        rs.getTimestamp("arrival_datetime").toLocalDateTime(),
                        rs.getTimestamp("departure_datetime").toLocalDateTime(),
                        TrainRunStatus.valueOf(rs.getString("status")),
                        rs.getLong("source_station_id"),
                        rs.getLong("destination_station_id")
                );

                trainRuns.add(trainRun);
            }
        }

        return trainRuns;
    }
}
