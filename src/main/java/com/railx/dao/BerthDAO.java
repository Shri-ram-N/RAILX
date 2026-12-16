package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.Berth;

public interface BerthDAO {

    int createBerths(Connection connection, List<Berth> berths) throws SQLException;

    Berth findBerthById(Connection connection, Long berthId) throws SQLException;

    List<Berth> findBerthsByCoachId(Connection connection, Long coachId) throws SQLException;

    int updateRacConfiguration(Connection connection, Long berthId, boolean racEligible, int racCapacity) throws SQLException;
}
