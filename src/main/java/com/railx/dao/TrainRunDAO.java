package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.TrainRun;
import com.railx.model.TrainStop;
import com.railx.model.enums.TrainRunStatus;

public interface TrainRunDAO {

    Long createTrainRun(Connection connection, TrainRun trainRun) throws SQLException;

    int updateTrainRun(Connection connection, TrainRun trainRun) throws SQLException;

    int addRouteStops(Connection connection, Long trainRunId, List<TrainStop> stops) throws SQLException;

    int updateTrainRunStatus(Connection connection, Long trainRunId, TrainRunStatus status) throws SQLException;

    TrainRun findTrainRunById(Connection connection, Long trainRunId) throws SQLException;

    List<TrainRun> findAllTrainRuns(Connection connection) throws SQLException;
}
