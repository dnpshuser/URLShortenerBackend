package com.dnpshuser.urlshortener;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public final class DatabaseConfig {
    private DatabaseConfig() {}

    public static Connection getConnection() throws SQLException {
        String url = Objects.requireNonNull(DotEnvLoader.get(Constants.ENV_DB_URL), "DB_URL must not be null.");
        String user = Objects.requireNonNull(DotEnvLoader.get(Constants.ENV_DB_USER), "DB_USER must not be null.");
        String password = Objects.requireNonNull(DotEnvLoader.get(Constants.ENV_DB_PASSWORD), "DB_Password must not be null.");
        if (url.isBlank()) {
            throw new IllegalArgumentException("DB_URL must not be blank.");
        }
        if (user.isBlank()) {
            throw new IllegalArgumentException("DB_USER must not be blank.");
        }
        if (password.isBlank()) {
            throw new IllegalArgumentException("DB_PASSWORD must not be blank.");
        }

        return DriverManager.getConnection(url, user, password);
    }
}