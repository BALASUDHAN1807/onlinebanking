package com.kdbank.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

/**
 * Settings come from environment variables, or from a kdbank.properties file in the folder the
 * server is started from. An environment variable wins over the file. Nothing secret lives in code.
 */
public final class AppConfig {
    private final Map<String, String> env;
    private final Properties file;

    public AppConfig(Map<String, String> env, Properties file) {
        this.env = env;
        this.file = file;
    }

    public static AppConfig load() {
        Properties file = new Properties();
        Path path = Path.of(System.getenv().getOrDefault("KDBANK_CONFIG", "kdbank.properties"));
        if (Files.isReadable(path)) {
            try (Reader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                file.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + path.toAbsolutePath(), e);
            }
        }
        return new AppConfig(System.getenv(), file);
    }

    public String get(String key, String fallback) {
        String value = env.get(key);
        if (value == null || value.isBlank()) value = file.getProperty(key);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public String require(String key) {
        String value = get(key, null);
        if (value == null) {
            throw new IllegalStateException("Setting " + key + " is missing. Copy kdbank.properties.example"
                    + " to kdbank.properties and fill it in, or set it as an environment variable.");
        }
        return value;
    }

    public boolean isOn(String key) {
        return Boolean.parseBoolean(get(key, "false"));
    }
}
