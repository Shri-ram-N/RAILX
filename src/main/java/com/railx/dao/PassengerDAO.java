package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.PassengerProfile;

public interface PassengerDAO {

    PassengerProfile saveProfile(Connection connection, PassengerProfile profile) throws SQLException;

    List<PassengerProfile> findByUserId(Connection connection, Long id) throws SQLException;

    PassengerProfile updateProfile(Connection connection, PassengerProfile profile) throws SQLException;

    boolean existsByIdAndUserId(Connection connection, Long passengerProfileId, Long userId) throws SQLException;

    int deleteProfile(Connection connection, Long passengerProfileId, Long userId) throws SQLException;
}
