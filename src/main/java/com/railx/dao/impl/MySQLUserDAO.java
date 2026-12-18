package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

import com.railx.dao.UserDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.model.User;
import com.railx.model.enums.UserRole;
import com.railx.model.enums.UserStatus;

public class MySQLUserDAO implements UserDAO {
    private final DatabaseConnectionManager connectionManager;

    public MySQLUserDAO(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    private static final String INSERT_USER = "insert into users (email, hashed_password, role, status) values (?, ?, ?, ?)";

    private static final String FIND_USER_BY_EMAIL = "select id, email, hashed_password, role, status, created_at, updated_at from users where email = ?";

    private static final String FIND_USER_BY_ID = "select id, email, hashed_password, role, status, created_at, updated_at FROM users where id = ?";

    private static final String UPDATE_USER = "update users set email = ?, hashed_password = ?, role = ?, status = ? where id = ?";

    private static final String EXISTS_BY_ROLE = "select exists(select 1 from users where role = ?)";

    private static final String FIND_ALL_USERS = "select id, email, role, status, created_at, updated_at from users order by id";

    private static final String UPDATE_USER_STATUS = "update users set status = ? where id = ? and role = 'PASSENGER'";

    private static final String FIND_USERS_BY_STATUS_AND_ROLE = "select id, email, role, status, created_at, updated_at from users where status = ? and role = ? order by id";

    private static final String UPDATE_PASSWORD = "update users set hashed_password = ? where id = ?";

    @Override
    public User saveUser(Connection connection, User user) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(INSERT_USER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getHashedPassword());
            ps.setString(3, user.getRole().name());
            ps.setString(4, user.getStatus().name());

            int rows = ps.executeUpdate();

            if (rows != 1) throw new SQLException("User registration failed.");

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) user.setId(rs.getLong(1));
                else throw new SQLException("Failed to retrieve generated user ID.");
                
            }
        }
        return user;
    }

    @Override
    public User findUserByEmail(Connection connection, String email) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(FIND_USER_BY_EMAIL)) {
            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapUser(rs);
                
                return null;
            }
        }
    }

    @Override
    public User findUserById(Connection connection, Long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(FIND_USER_BY_ID)) {
            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapUser(rs);
                return null;
            }
        }
    }

    @Override
    public User updateUser(Connection connection, User user) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE_USER)) {
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getHashedPassword());
            ps.setString(3, user.getRole().name());
            ps.setString(4, user.getStatus().name());
            ps.setLong(5, user.getId());

            int rows = ps.executeUpdate();

            if (rows != 1) throw new SQLException("User update failed.");
        }
        return user;
    }

    @Override
    public User findUserByEmail(String email) throws SQLException {
        try (Connection con = connectionManager.getConnection()) {
            return findUserByEmail(con, email);
        }
    }

    @Override
    public boolean existsByRole(Connection connection, UserRole role) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(EXISTS_BY_ROLE)) {
            ps.setString(1, role.name());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean(1);
            }
        }
        return false;
    }

    @Override
    public List<User> findAllUsers(Connection connection) throws SQLException {
        List<User> users = new java.util.ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_ALL_USERS);
            ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Timestamp createdAt = rs.getTimestamp("created_at");
                Timestamp updatedAt = rs.getTimestamp("updated_at");

                users.add(new User(rs.getLong("id"), rs.getString("email"), null, UserRole.valueOf(rs.getString("role")), UserStatus.valueOf(rs.getString("status")), createdAt != null ? createdAt.toLocalDateTime() : null, updatedAt != null ? updatedAt.toLocalDateTime() : null));
            }
        }

        return users;
    }

    @Override
    public boolean updateUserStatus(Connection connection, Long userId, UserStatus status) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE_USER_STATUS)) {
            ps.setString(1, status.name());
            ps.setLong(2, userId);

            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public List<User> findUsersByStatusAndRole(Connection connection, UserStatus status, UserRole role) throws SQLException {
        List<User> users = new java.util.ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_USERS_BY_STATUS_AND_ROLE)) {
            ps.setString(1, status.name());
            ps.setString(2, role.name());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp createdAt = rs.getTimestamp("created_at");
                    Timestamp updatedAt = rs.getTimestamp("updated_at");
                    users.add(new User(rs.getLong("id"),rs.getString("email"),null,UserRole.valueOf(rs.getString("role")),UserStatus.valueOf(rs.getString("status")),createdAt != null ? createdAt.toLocalDateTime() : null,updatedAt != null ? updatedAt.toLocalDateTime() : null));
                }
            }
        }

        return users;
    }

    @Override
    public boolean updatePassword(Connection connection, Long userId, String hashedPassword) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(UPDATE_PASSWORD)) {
            ps.setString(1, hashedPassword);
            ps.setLong(2, userId);

            return ps.executeUpdate() == 1;
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        Timestamp updatedAt = rs.getTimestamp("updated_at");

        return new User(rs.getLong("id"),rs.getString("email"),rs.getString("hashed_password"),UserRole.valueOf(rs.getString("role")),UserStatus.valueOf(rs.getString("status")),createdAt != null ? createdAt.toLocalDateTime() : null,updatedAt != null ? updatedAt.toLocalDateTime() : null);
    }
}