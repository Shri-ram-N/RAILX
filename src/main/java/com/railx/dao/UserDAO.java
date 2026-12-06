package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;

import com.railx.model.User;
import com.railx.model.enums.UserRole;

public interface UserDAO{

    User saveUser(Connection connection, User user) throws SQLException;

    User findUserByEmail(Connection connection, String email) throws SQLException;

    User findUserById(Connection connection, Long id) throws SQLException;

    User updateUser(Connection connection, User user) throws SQLException;

    User findUserByEmail(String email) throws SQLException;

    boolean existsByRole(Connection connection, UserRole role) throws SQLException;
} 