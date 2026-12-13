package com.dnpshuser.urlshortener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public final class RequestHandler {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String REDIRECT_PREFIX = "/url/";

    private RequestHandler() {}

    public static void handleUrlShorteningRequest(HttpExchange exchange, UrlShortenerService service) throws IOException {
        try {
            Helpers.addCorsHeaders(exchange);

            Constants.HttpMethod method = Constants.HttpMethod.fromString(exchange.getRequestMethod());
            if (method == Constants.HttpMethod.OPTIONS) {
                exchange.sendResponseHeaders(Constants.HttpStatus.NO_CONTENT.code(), -1);
                return;
            }

            if (method != Constants.HttpMethod.POST) {
                sendJson(exchange, Constants.HttpStatus.METHOD_NOT_ALLOWED.code(), "{\"error\":\"Method not allowed\"}");
                return;
            }

            JsonNode body;
            try (InputStream is = exchange.getRequestBody()) {
                body = OBJECT_MAPPER.readTree(is);
            } catch (IOException ex) {
                sendJson(exchange, Constants.HttpStatus.BAD_REQUEST.code(), "{\"error\":\"Invalid JSON body\"}");
                return;
            }

            if (body == null || !body.hasNonNull("longUrl")) {
                sendJson(exchange, Constants.HttpStatus.BAD_REQUEST.code(), "{\"error\":\"longUrl is required\"}");
                return;
            }

            String longUrl = body.get("longUrl").asText(null);
            String prefix = body.has("prefix") && !body.get("prefix").isNull()
                    ? body.get("prefix").asText(null)
                    : null;

            String code = service.shorten(longUrl, prefix);
            String jsonResponse = OBJECT_MAPPER.writeValueAsString(
                    OBJECT_MAPPER.createObjectNode().put("code", code)
            );
            sendJson(exchange, Constants.HttpStatus.CREATED.code(), jsonResponse);
        } catch (IllegalArgumentException ex) {
            sendJson(exchange, Constants.HttpStatus.BAD_REQUEST.code(), escapeJsonError(ex.getMessage()));
        } catch (UrlShortenerService.DuplicateCodeException ex) {
            sendJson(exchange, Constants.HttpStatus.CONFLICT.code(), escapeJsonError(ex.getMessage()));
        } catch (IllegalStateException ex) {
            sendJson(exchange, Constants.HttpStatus.INTERNAL_SERVER_ERROR.code(), "{\"error\":\"Internal server error\"}");
        } finally {
            exchange.close();
        }
    }

    public static void handleUrlRedirectionRequest(HttpExchange exchange, UrlShortenerService service) throws IOException {
        try {
            Helpers.addCorsHeaders(exchange);

            Constants.HttpMethod method = Constants.HttpMethod.fromString(exchange.getRequestMethod());
            if (method == Constants.HttpMethod.OPTIONS) {
                exchange.sendResponseHeaders(Constants.HttpStatus.NO_CONTENT.code(), -1);
                return;
            }

            if (method != Constants.HttpMethod.GET) {
                sendJson(exchange, Constants.HttpStatus.METHOD_NOT_ALLOWED.code(), "{\"error\":\"Method not allowed\"}");
                return;
            }

            String code = extractCode(exchange);
            if (code == null) {
                sendJson(exchange, Constants.HttpStatus.BAD_REQUEST.code(), "{\"error\":\"Invalid short code\"}");
                return;
            }

            String longUrl = service.resolve(code);
            if (longUrl == null) {
                sendJson(exchange, Constants.HttpStatus.NOT_FOUND.code(), "{\"error\":\"Short URL not found\"}");
                return;
            }

            exchange.getResponseHeaders().set(Constants.HEADER_LOCATION, longUrl);
            exchange.sendResponseHeaders(Constants.HttpStatus.FOUND.code(), -1);
        } catch (IllegalStateException ex) {
            sendJson(exchange, Constants.HttpStatus.INTERNAL_SERVER_ERROR.code(), "{\"error\":\"Internal server error\"}");
        } finally {
            exchange.close();
        }
    }

    private static String extractCode(HttpExchange exchange) {
        String path = exchange.getRequestURI().getPath();
        if (path == null || !path.startsWith(REDIRECT_PREFIX)) {
            return null;
        }
        String remainder = path.substring(REDIRECT_PREFIX.length());
        if (remainder.isBlank() || remainder.contains("/")) {
            return null;
        }
        return remainder;
    }

    private static String escapeJsonError(String message) {
        try {
            return OBJECT_MAPPER.writeValueAsString(
                    OBJECT_MAPPER.createObjectNode().put("error", message)
            );
        } catch (Exception ignored) {
            return "{\"error\":\"Request failed\"}";
        }
    }

    private static void sendJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(Constants.HEADER_CONTENT_TYPE, Constants.CONTENT_TYPE_JSON);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}