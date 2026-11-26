package com.itm.selenium.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * ConfigReader
 * ─────────────────────────────────────────────────────────────────────────────
 * Singleton utility that loads key-value pairs from
 * src/main/resources/config.properties exactly once and exposes them through
 * static helper methods.  All test classes and page objects read application
 * settings (URL, credentials, timeouts, test-data values) from this class so
 * that nothing is hard-coded inside the test/page layer.
 */
public class ConfigReader {

    private static final Logger log = LogManager.getLogger(ConfigReader.class);
    private static final Properties properties = new Properties();

    // Static initialiser – runs once when the class is first referenced
    static {
        try (InputStream is = ConfigReader.class
                .getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (is == null) {
                throw new RuntimeException(
                        "config.properties not found on the classpath. " +
                        "Ensure it exists under src/main/resources/");
            }
            properties.load(is);
            log.info("config.properties loaded successfully.");

        } catch (IOException e) {
            throw new RuntimeException("Failed to load config.properties", e);
        }
    }

    // ─── private constructor – utility class, not instantiable ───────────────
    private ConfigReader() { }

    // ─── Core accessor ───────────────────────────────────────────────────────

    /**
     * Returns the value associated with the given key.
     * Throws RuntimeException when the key is missing so tests fail fast.
     */
    public static String get(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new RuntimeException(
                    "Missing or blank property '" + key + "' in config.properties");
        }
        return value.trim();
    }

    // ─── Convenience getters ─────────────────────────────────────────────────

    public static String getBaseUrl()          { return get("base.url"); }
    public static String getUsername()         { return get("username"); }
    public static String getPassword()         { return get("password"); }
    public static String getBrowser()          { return get("browser"); }
    public static int    getImplicitWait()     { return Integer.parseInt(get("implicit.wait")); }
    public static int    getExplicitWait()     { return Integer.parseInt(get("explicit.wait")); }
    public static boolean isScreenshotEnabled(){ return Boolean.parseBoolean(get("screenshot.on.failure")); }
    public static String getReportPath()       { return get("report.path"); }
    public static String getScreenshotPath()   { return get("screenshot.path"); }

    // ─── Test-data getters ───────────────────────────────────────────────────

    public static String getExistingUsername()    { return get("test.existing.username"); }
    public static String getNonExistentUsername() { return get("test.nonexistent.username"); }
    public static String getUserRole()            { return get("test.user.role"); }
    public static String getEmployeeName()        { return get("test.employee.name"); }
    public static String getStatus()              { return get("test.status"); }
}
