package com.railx.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import io.github.cdimascio.dotenv.Dotenv;

public class DatabaseConnectionManager {

    private final String jdbcUrl;
    private final String username;
    private final String password;

    public DatabaseConnectionManager() {
        Dotenv dotenv = Dotenv.configure().directory(".").filename(".env").load();

        this.jdbcUrl = dotenv.get("DB_URL");
        this.username = dotenv.get("DB_USERNAME");
        this.password = dotenv.get("DB_PASSWORD");

        if (jdbcUrl == null || jdbcUrl.isBlank()) throw new IllegalStateException("DB_URL is missing in .env");
        if (username == null || username.isBlank()) throw new IllegalStateException("DB_USERNAME is missing in .env");
        if (password == null) throw new IllegalStateException("DB_PASSWORD is missing in .env");
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }
}