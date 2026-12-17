package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.railx.dao.ApplicationSetupDAO;

public class MySQLApplicationSetupDAO implements ApplicationSetupDAO {

    private static final String CHECK_ADMIN_INITIALIZED = "select admin_initialized from application_setup where id = 1 for update";

    private static final String MARK_ADMIN_INITIALIZED = "update application_setup set admin_initialized = true where id = 1";

    @Override
    public boolean isAdminInitialized(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(CHECK_ADMIN_INITIALIZED);
             ResultSet resultSet = statement.executeQuery()) {

            if (!resultSet.next()) {
                throw new SQLException("Application setup record not found.");
            }

            return resultSet.getBoolean("admin_initialized");
        }
    }

    @Override
    public int markAdminInitialized(Connection connection) throws SQLException {
        try (PreparedStatement s = connection.prepareStatement(MARK_ADMIN_INITIALIZED)) {
            return s.executeUpdate();
        }
    }
}