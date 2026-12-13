package com.dnpshuser.urlshortener;

import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class UrlShortenerService {
    private static final String BASE62_ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int BASE = BASE62_ALPHABET.length();
    private static final int MIN_CODE_LENGTH = 3;

    private static final String CLAIM_COUNTER_SQL =
            "UPDATE public.url_counter " +
            "SET next_val = next_val + 1 " +
            "WHERE id = 1 " +
            "RETURNING (next_val - 1) AS current_val";

    private static final String INSERT_MAPPING_SQL =
            "INSERT INTO public.url_mappings (code, long_url, prefix) VALUES (?, ?, ?)";

    private static final String SELECT_URL_SQL =
            "SELECT long_url FROM public.url_mappings WHERE code = ?";

    public String shorten(String longUrl, String prefix) {
        validateUrl(longUrl);
        String trimmedUrl = longUrl.trim();

        String normalizedPrefix = null;
        if (prefix != null && !prefix.isBlank()) {
            normalizedPrefix = prefix.trim();
            validatePrefix(normalizedPrefix);
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            
            long counterValue = nextCounterValue(conn);
            String base62code = encodeBase62(counterValue, MIN_CODE_LENGTH);
            String code;
            if (normalizedPrefix != null) {
                code = normalizedPrefix + base62code;
            } else {
                code = base62code;
            }
            insertMapping(conn, code, trimmedUrl, null);
            return code;
        } catch (SQLException e) {
            if (Constants.PG_SQLSTATE_UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new DuplicateCodeException("Short code or prefix already exists", e);
            }
            throw new IllegalStateException("Failed to save URL mapping", e);
        }
    }

    public String resolve(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_URL_SQL)) {

            ps.setString(1, code.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("long_url");
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to resolve short code: " + code, e);
        }
    }

    private long nextCounterValue(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(CLAIM_COUNTER_SQL);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong("current_val");
            }
            throw new IllegalStateException("Counter row id=1 missing in public.url_counter");
        }
    }

    private void insertMapping(Connection conn, String code, String longUrl, String prefix) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_MAPPING_SQL)) {
            ps.setString(1, code);
            ps.setString(2, longUrl);
            if (prefix == null) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, prefix);
            }
            ps.executeUpdate();
        }
    }

    private String encodeBase62(long value, int minLength) {
        if (value < 0) {
            throw new IllegalArgumentException("Counter value must be non-negative");
        }

        StringBuilder sb = new StringBuilder();
        long current = value;
        do {
            int rem = (int) (current % BASE);
            sb.append(BASE62_ALPHABET.charAt(rem));
            current /= BASE;
        } while (current > 0);

        while (sb.length() < minLength) {
            sb.append(BASE62_ALPHABET.charAt(0));
        }

        return sb.reverse().toString();
    }

    private void validateUrl(String longUrl) {
        if (longUrl == null || longUrl.isBlank()) {
            throw new IllegalArgumentException("longUrl is required");
        }
        URI uri = URI.create(longUrl.trim());
        String scheme = uri.getScheme();
        if (uri.getHost() == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("longUrl must use http or https");
        }
    }

    private void validatePrefix(String prefix) {
        String pattern = "[A-Za-z0-9_-]{" + Constants.MIN_PREFIX_LENGTH + "," + Constants.MAX_PREFIX_LENGTH + "}";
        if (!prefix.matches(pattern)) {
            throw new IllegalArgumentException(
                    "Prefix must be " + Constants.MIN_PREFIX_LENGTH + "-" + Constants.MAX_PREFIX_LENGTH +
                    " chars (letters, numbers, '-', '_')"
            );
        }
    }

    public static class DuplicateCodeException extends RuntimeException {
        public DuplicateCodeException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}