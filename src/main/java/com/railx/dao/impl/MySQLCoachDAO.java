package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.CoachDAO;
import com.railx.model.Coach;
import com.railx.model.enums.TravelClass;

public class MySQLCoachDAO implements CoachDAO {

    private static final String CREATE_COACH = "insert into coaches (train_id, coach_number, class_type) values (?, ?, ?)";

    private static final String FIND_COACH_BY_ID = "select id, train_id, coach_number, class_type from coaches where id = ?";

    private static final String FIND_COACHES_BY_TRAIN_ID = "select id, train_id, coach_number, class_type from coaches where train_id = ? order by id";

    @Override
    public Long createCoach(Connection connection, Coach coach) throws SQLException {
        if (coach == null) throw new IllegalArgumentException("Coach cannot be null");
        if (coach.getTrainId() == null || coach.getTrainId() <= 0) throw new IllegalArgumentException("Invalid train ID");
        if (coach.getCoachNumber() == null || coach.getCoachNumber().isBlank()) throw new IllegalArgumentException("Coach number is required");
        if (coach.getClassType() == null) throw new IllegalArgumentException("Coach class is required");

        try (PreparedStatement ps = connection.prepareStatement(CREATE_COACH, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, coach.getTrainId());
            ps.setString(2, coach.getCoachNumber());
            ps.setString(3, coach.getClassType().name());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) throw new SQLException("Creating coach failed");

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Creating coach failed, no ID returned");
    }

    @Override
    public Coach findCoachById(Connection connection, Long coachId) throws SQLException {
        if (coachId == null || coachId <= 0) throw new IllegalArgumentException("Invalid coach ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_COACH_BY_ID)) {
            ps.setLong(1, coachId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapCoach(rs);
            }
        }
        return null;
    }

    @Override
    public List<Coach> findCoachesByTrainId(Connection connection, Long trainId) throws SQLException {
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");

        List<Coach> coaches = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(FIND_COACHES_BY_TRAIN_ID)) {

            ps.setLong(1, trainId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    coaches.add(mapCoach(rs));
                }
            }
        }
        return coaches;
    }

    private Coach mapCoach(ResultSet rs) throws SQLException {
        return new Coach(rs.getLong("id"),rs.getLong("train_id"),rs.getString("coach_number"),TravelClass.valueOf(rs.getString("class_type")));
    }
}
