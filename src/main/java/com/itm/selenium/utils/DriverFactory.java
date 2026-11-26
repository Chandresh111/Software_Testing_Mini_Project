package com.itm.selenium.utils;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import java.time.Duration;

/**
 * DriverFactory
 * ─────────────────────────────────────────────────────────────────────────────
 * Responsible for creating and destroying WebDriver instances.
 * Uses WebDriverManager to automatically download and configure the matching
 * browser driver binary – no manual driver installation is required.
 *
 * Browser selection priority (highest → lowest):
 *   1. JVM system property  -Dbrowser=chrome|firefox|edge   (command-line override)
 *   2. config.properties    browser=chrome|firefox|edge
 *   3. Default              chrome
 */
public class DriverFactory {

    private static final Logger log = LogManager.getLogger(DriverFactory.class);

    private static final Duration PAGE_LOAD_TIMEOUT = Duration.ofSeconds(90);
    private static final Duration SCRIPT_TIMEOUT    = Duration.ofSeconds(30);

    // ThreadLocal enables isolated driver lifecycle per test thread
    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();

    // ─── private constructor – static utility ────────────────────────────────
    private DriverFactory() { }

    // ─── WebDriver lifecycle ─────────────────────────────────────────────────

    /**
     * Creates, configures, and stores a new WebDriver for the current thread.
     * Browser type is resolved from JVM system property then config.properties.
     */
    public static void initDriver() {
        String browser = resolveBrowser();
        log.info("Initialising WebDriver for browser: {}", browser);

        WebDriver driver = switch (browser.toLowerCase()) {
            case "firefox" -> createFirefoxDriver();
            case "edge"    -> createEdgeDriver();
            default        -> createChromeDriver();
        };

        try {
            driver.manage().window().maximize();
            driver.manage().timeouts().implicitlyWait(
                Duration.ofSeconds(ConfigReader.getImplicitWait()));
            driver.manage().timeouts().pageLoadTimeout(PAGE_LOAD_TIMEOUT);
            driver.manage().timeouts().scriptTimeout(SCRIPT_TIMEOUT);
            driverThreadLocal.set(driver);
            log.info("WebDriver initialised successfully.");
        } catch (Exception e) {
            log.error("Failed to configure WebDriver after launch: {}", e.getMessage());
            try {
                driver.quit();
            } catch (Exception quitEx) {
                log.warn("Error quitting partially initialised WebDriver: {}", quitEx.getMessage());
            }
            driverThreadLocal.remove();
            throw e;
        }
    }

    /** Returns {@code true} if a WebDriver instance exists for the current thread. */
    public static boolean hasDriver() {
        return driverThreadLocal.get() != null;
    }

    /** Returns the current thread's WebDriver instance. */
    public static WebDriver getDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver == null) {
            throw new IllegalStateException(
                "WebDriver has not been initialised for this thread. " +
                "Call DriverFactory.initDriver() first.");
        }
        return driver;
    }

    /** Quits the browser safely and clears the ThreadLocal to prevent leaks. */
    public static void quitDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver != null) {
            log.info("Quitting WebDriver.");
            try {
                driver.quit();
            } catch (Exception e) {
                log.warn("Error while quitting WebDriver: {}", e.getMessage());
            } finally {
                driverThreadLocal.remove();
            }
        }
    }

    // ─── Browser-specific factory methods ────────────────────────────────────

    private static WebDriver createChromeDriver() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments(
            "--start-maximized",
            "--disable-notifications"
        );
        return new ChromeDriver(options);
    }

    private static WebDriver createFirefoxDriver() {
        WebDriverManager.firefoxdriver().setup();
        FirefoxOptions options = new FirefoxOptions();
        options.addArguments("--start-maximized");
        return new FirefoxDriver(options);
    }

    private static WebDriver createEdgeDriver() {
        WebDriverManager.edgedriver().setup();
        EdgeOptions options = new EdgeOptions();
        options.addArguments("--start-maximized", "--disable-notifications");
        return new EdgeDriver(options);
    }

    // ─── Helper ──────────────────────────────────────────────────────────────

    private static String resolveBrowser() {
        String sysProp = System.getProperty("browser");
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        try {
            return ConfigReader.getBrowser();
        } catch (Exception e) {
            log.warn("Could not read browser from config.properties – defaulting to chrome.");
            return "chrome";
        }
    }
}
