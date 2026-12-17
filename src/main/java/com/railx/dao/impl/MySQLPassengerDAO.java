package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.PassengerDAO;
import com.railx.model.PassengerProfile;
import com.railx.model.enums.Gender;

public class MySQLPassengerDAO implements PassengerDAO {

    private static final String INSERT_PROFILE = "insert into passenger_profiles (user_id, full_name, date_of_birth, gender, phone) values (?, ?, ?, ?, ?)";

    private static final String FIND_PROFILES_BY_USER_ID = "select passenger_profile_id, user_id, full_name, date_of_birth, gender, phone from passenger_profiles where user_id = ?";

    private static final String UPDATE_PROFILE = "update passenger_profiles set full_name = ?, date_of_birth = ?, gender = ?, phone = ? where passenger_profile_id = ? and user_id = ?";

    private static final String EXISTS_BY_ID_AND_USER_ID = "select exists(select 1 from passenger_profiles where passenger_profile_id = ? and user_id = ?)";

    private static final String DELETE_PROFILE = "delete from passenger_profiles where passenger_profile_id = ? and user_id = ?";

    @Override
    public PassengerProfile saveProfile(Connection connection, PassengerProfile profile) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(INSERT_PROFILE, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, profile.getUserId());
            ps.setString(2, profile.getFullName());
            ps.setDate(3, java.sql.Date.valueOf(profile.getDateOfBirth()));
            ps.setString(4, profile.getGender().name());
            ps.setString(5, profile.getPhone());

            int rows = ps.executeUpdate();

            if (rows != 1) throw new SQLException("Passenger profile creation failed.");

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) profile.setPassengerProfileId(rs.getLong(1));
                else throw new SQLException("Failed to retrieve generated passenger profile ID.");
            }
        }

        return profile;
    }

    @Override
    public List<PassengerProfile> findByUserId(Connection connection, Long id) throws SQLException {
        List<PassengerProfile> profiles = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_PROFILES_BY_USER_ID)) {
            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) profiles.add(mapProfile(rs));
            }
        }

        return profiles;
    }

    @Override
    public PassengerProfile updateProfile(Connection connection, PassengerProfile profile) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE_PROFILE)) {
            ps.setString(1, profile.getFullName());
            ps.setDate(2, java.sql.Date.valueOf(profile.getDateOfBirth()));
            ps.setString(3, profile.getGender().name());
            ps.setString(4, profile.getPhone());
            ps.setLong(5, profile.getPassengerProfileId());
            ps.setLong(6, profile.getUserId());
            int rows = ps.executeUpdate();

            if (rows != 1) throw new SQLException("Passenger profile update failed.");
        }
        return profile;
    }

    @Override
    public boolean existsByIdAndUserId(Connection connection, Long passengerProfileId, Long userId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(EXISTS_BY_ID_AND_USER_ID)) {
            ps.setLong(1, passengerProfileId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean(1);
                return false;
            }
        }
    }

    @Override
    public int deleteProfile(Connection connection, Long passengerProfileId, Long userId) throws SQLException {
        if (connection == null) throw new IllegalArgumentException("Connection cannot be null");
        if (passengerProfileId == null || passengerProfileId <= 0) throw new IllegalArgumentException("Invalid passenger profile ID");
        if (userId == null || userId <= 0) throw new IllegalArgumentException("Invalid user ID");

        try (PreparedStatement ps = connection.prepareStatement(DELETE_PROFILE)) {
            ps.setLong(1, passengerProfileId);
            ps.setLong(2, userId);
            return ps.executeUpdate();
        }
    }

    private PassengerProfile mapProfile(ResultSet rs) throws SQLException {
        return new PassengerProfile(rs.getLong("passenger_profile_id"),rs.getLong("user_id"),rs.getString("full_name"),rs.getDate("date_of_birth").toLocalDate(),Gender.valueOf(rs.getString("gender")),rs.getString("phone"));
    }
}