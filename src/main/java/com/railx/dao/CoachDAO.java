package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.Coach;

public interface CoachDAO {

    Long createCoach(Connection connection, Coach coach) throws SQLException;

    Coach findCoachById(Connection connection, Long coachId) throws SQLException;

    List<Coach> findCoachesByTrainId(Connection connection, Long trainId) throws SQLException;
}
