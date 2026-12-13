package com.dnpshuser.urlshortener;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class SchemaInitializer {
    private static final String CREATE_MAPPINGS_SQL = """
            CREATE TABLE IF NOT EXISTS public.url_mappings (
            code VARCHAR(32) PRIMARY KEY,
            long_url TEXT NOT NULL,
            prefix TEXT,
            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""";

    private static final String CREATE_COUNTER_SQL = """
            CREATE TABLE IF NOT EXISTS public.url_counter (
            id SMALLINT PRIMARY KEY, 
            next_val BIGINT NOT NULL
            )""";

    private static final String SEED_COUNTER_SQL = """
            INSERT INTO public.url_counter (id, next_val) 
            VALUES (1, 0) 
            ON CONFLICT (id) DO NOTHING""";

    private SchemaInitializer() {}

    public static void ensureReady() {
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_MAPPINGS_SQL);
            stmt.execute(CREATE_COUNTER_SQL);
            stmt.execute(SEED_COUNTER_SQL);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize database schema", e);
        }
    }
}