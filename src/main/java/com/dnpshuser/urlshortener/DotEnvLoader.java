package com.dnpshuser.urlshortener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class DotEnvLoader {
    private static final Map<String, String> VALUES = load();

    private DotEnvLoader() {}

    private static Map<String, String> load() {
        Path envPath = Path.of(".env");
        if (!Files.exists(envPath)) {
            envPath = Path.of("backend", ".env");
        }
        if (!Files.exists(envPath)) {
            return Collections.emptyMap();
        }

        Map<String, String> map = new HashMap<>();
        try {
            for (String rawLine : Files.readAllLines(envPath)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIdx).trim();
                String val = line.substring(eqIdx + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\"")) ||
                    (val.startsWith("'") && val.endsWith("'"))) {
                    val = val.substring(1, val.length() - 1);
                }
                map.put(key, val);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read .env file", e);
        }
        return map;
    }

    public static String get(String key) {
        String fileVal = VALUES.get(key);
        if (fileVal != null && !fileVal.isBlank()) {
            return fileVal;
        }
        String envVal = System.getenv(key);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        return null;
    }
}