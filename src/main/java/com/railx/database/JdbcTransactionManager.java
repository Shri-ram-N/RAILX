package com.railx.database;

import java.sql.Connection;
import java.sql.SQLException;

public class JdbcTransactionManager implements TransactionManager{
    private final DatabaseConnectionManager connection;
    
    public JdbcTransactionManager(DatabaseConnectionManager connection) {
        this.connection = connection;
    }

    @Override
    public Connection begin() throws SQLException {
        Connection con = connection.getConnection();

        try {
            con.setAutoCommit(false);
            return con;
        } 
        catch (SQLException e) {
            try {
                con.close();
            } 
            catch (SQLException closeException) {
                e.addSuppressed(closeException);
            }
            throw e;
        }
    }

    @Override
    public void commit(Connection connection) throws SQLException {
        connection.commit();
    }

    @Override
    public void rollback(Connection connection) throws SQLException {
        connection.rollback();
    }
}
