package com.dnpshuser.urlshortener;

public final class Constants {
    private Constants() {
        // Prevent instantiation of utility/constants holder
    }

    // Environment & Database keys
    public static final String ENV_DB_URL = "DB_URL";
    public static final String ENV_DB_USER = "DB_USER";
    public static final String ENV_DB_PASSWORD = "DB_PASSWORD";

    public static final String PG_SQLSTATE_UNIQUE_VIOLATION = "23505";

    // HTTP & CORS
    public static final String HEADER_LOCATION = "Location";
    public static final String HEADER_CONTENT_TYPE = "Content-Type";
    public static final String HEADER_ALLOW_ORIGIN = "Access-Control-Allow-Origin";
    public static final String HEADER_ALLOW_METHODS = "Access-Control-Allow-Methods";
    public static final String HEADER_ALLOW_HEADERS = "Access-Control-Allow-Headers";

    public static final String CONTENT_TYPE_JSON = "application/json; charset=UTF-8";
    public static final String CONTENT_TYPE_TEXT = "text/plain; charset=UTF-8";

    // Validation bounds
    public static final int MIN_PREFIX_LENGTH = 3;
    public static final int MAX_PREFIX_LENGTH = 15;

    public enum HttpMethod {
        GET,
        POST,
        PUT,
        DELETE,
        OPTIONS;

        public static HttpMethod fromString(String method) {
            if (method == null) {
                return null;
            }
            try {
                return HttpMethod.valueOf(method.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }

    public enum HttpStatus {
        OK(200),
        CREATED(201),
        NO_CONTENT(204),
        FOUND(302),
        BAD_REQUEST(400),
        NOT_FOUND(404),
        METHOD_NOT_ALLOWED(405),
        CONFLICT(409),
        INTERNAL_SERVER_ERROR(500);

        private final int code;

        HttpStatus(int code) {
            this.code = code;
        }

        public int code() {
            return code;
        }
    }
}