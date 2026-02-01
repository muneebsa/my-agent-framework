package com.myagent.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Simple .env file reader.
 * Reads from .env file in project root, falls back to system environment.
 *
 * @author Muneeb Ahmad
 */
public class Env {

    private static final Map<String, String> env = new HashMap<>();

    static {
        load();
    }

    private static void load() {
        Path envFile = Path.of(".env");
        if (Files.exists(envFile)) {
            try {
                Files.readAllLines(envFile).forEach(line -> {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("#") && line.contains("=")) {
                        int idx = line.indexOf('=');
                        String key = line.substring(0, idx).trim();
                        String value = line.substring(idx + 1).trim();
                        // Remove surrounding quotes if present
                        if ((value.startsWith("\"") && value.endsWith("\"")) ||
                            (value.startsWith("'") && value.endsWith("'"))) {
                            value = value.substring(1, value.length() - 1);
                        }
                        env.put(key, value);
                    }
                });
            } catch (IOException e) {
                // Ignore, will fall back to system env
            }
        }
    }

    /**
     * Get environment variable. Checks .env file first, then system environment.
     */
    public static String get(String key) {
        String value = env.get(key);
        if (value == null) {
            value = System.getenv(key);
        }
        return value;
    }

    /**
     * Get environment variable with a default value.
     */
    public static String get(String key, String defaultValue) {
        String value = get(key);
        return value != null ? value : defaultValue;
    }

    /**
     * Get required environment variable. Throws if not found.
     */
    public static String require(String key) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                "Required environment variable " + key + " not found. " +
                "Set it in .env file or as system environment variable."
            );
        }
        return value;
    }
}
