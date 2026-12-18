package com.railx.service.user;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.railx.dao.UserDAO;
import com.railx.database.TransactionManager;
import com.railx.model.User;
import com.railx.model.enums.UserRole;
import com.railx.model.enums.UserStatus;
import com.railx.service.auth.SessionManager;

public class UserManagementService {
    private final UserDAO userDAO;
    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;

    public UserManagementService(UserDAO userDAO, TransactionManager transactionManager, SessionManager sessionManager) {
        this.userDAO = userDAO;
        this.transactionManager = transactionManager;
        this.sessionManager = sessionManager;
    }

    public List<User> getAllUsers() throws SQLException {
        sessionManager.requireAdmin();

        try (Connection connection = transactionManager.begin()) {
            try {
                List<User> users = userDAO.findAllUsers(connection);
                transactionManager.commit(connection);
                return users;
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }

                throw e;
            }
        }
    }

    public void blockUser(Long userId) throws SQLException {
        sessionManager.requireAdmin();
        updateUserStatus(userId, UserStatus.BLOCKED);
    }

    public void unblockUser(Long userId) throws SQLException {
        sessionManager.requireAdmin();
        updateUserStatus(userId, UserStatus.ACTIVE);
    }

    private void updateUserStatus(Long userId, UserStatus status) throws SQLException {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("Invalid user ID.");

        try (Connection connection = transactionManager.begin()) {
            try {
                User user = userDAO.findUserById(connection, userId);

                if (user == null) throw new IllegalArgumentException("User not found.");
                if (user.getRole() != UserRole.PASSENGER) throw new IllegalArgumentException("Admin accounts cannot be modified.");
                if (user.getStatus() == status) throw new IllegalArgumentException("User is already " + status.name().toLowerCase() + ".");

                boolean updated = userDAO.updateUserStatus(connection, userId, status);

                if (!updated) throw new SQLException("Failed to update user status.");

                transactionManager.commit(connection);
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }

                throw e;
            }
        }
    }

    public List<User> getBlockedUsers() throws SQLException {
        sessionManager.requireAdmin();

        try (Connection connection = transactionManager.begin()) {
            try {
                List<User> users = userDAO.findUsersByStatusAndRole(connection, UserStatus.BLOCKED, UserRole.PASSENGER);
                transactionManager.commit(connection);
                return users;
            }
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }

                throw e;
            }
        }
    }
}
