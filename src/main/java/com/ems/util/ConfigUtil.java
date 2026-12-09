package com.ems.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Loads configuration from environment variables with optional classpath db.properties fallback. */
public final class ConfigUtil {
    private static final Properties FILE_PROPS = loadProperties();

    private ConfigUtil() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = ConfigUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // Optional local config file; environment variables remain primary.
        }
        return props;
    }

    public static String get(String envName, String propKey, String defaultValue) {
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String sys = System.getProperty(envName);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String prop = FILE_PROPS.getProperty(propKey);
        if (prop != null && !prop.isBlank()) {
            return prop.trim();
        }
        return defaultValue;
    }

    public static String require(String envName, String propKey) {
        String value = get(envName, propKey, null);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required configuration: set environment variable " + envName
                            + " or property '" + propKey + "' in db.properties.");
        }
        return value;
    }
}
