package com.railx.database;

import java.sql.Connection;
import java.sql.SQLException;

public interface TransactionManager {
    
    Connection begin() throws SQLException;

    void commit(Connection connection) throws SQLException;

    void rollback(Connection connection) throws SQLException;
}
