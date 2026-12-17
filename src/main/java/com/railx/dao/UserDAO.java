package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.model.User;
import com.railx.model.enums.UserRole;
import com.railx.model.enums.UserStatus;

public interface UserDAO{

    User saveUser(Connection connection, User user) throws SQLException;

    User findUserByEmail(Connection connection, String email) throws SQLException;

    User findUserById(Connection connection, Long id) throws SQLException;

    User updateUser(Connection connection, User user) throws SQLException;

    User findUserByEmail(String email) throws SQLException;

    boolean existsByRole(Connection connection, UserRole role) throws SQLException;

    List<User> findAllUsers(Connection connection) throws SQLException;

    boolean updateUserStatus(Connection connection, Long userId, UserStatus status) throws SQLException;
} 