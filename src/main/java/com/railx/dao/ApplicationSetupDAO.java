package com.railx.dao;

import java.sql.Connection;
import java.sql.SQLException;

public interface ApplicationSetupDAO {

    boolean isAdminInitialized(Connection connection) throws SQLException;

    int markAdminInitialized(Connection connection) throws SQLException;
}