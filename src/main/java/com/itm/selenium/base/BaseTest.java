package com.itm.selenium.base;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.itm.selenium.utils.ConfigReader;
import com.itm.selenium.utils.DriverFactory;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * BaseTest
 * ─────────────────────────────────────────────────────────────────────────────
 * Super-class for all TestNG test classes in this framework.
 *
 * Provides:
 *   • Separated browser initialisation and URL navigation with safe failure cleanup.
 *   • ExtentReports HTML report setup, per-test ExtentTest node, and suite flush.
 *   • Null-safe tearDown() that never throws even when setup fails.
 *   • Failure screenshot capture saved to test-output/screenshots/.
 */
public class BaseTest {

    protected static final Logger log = LogManager.getLogger(BaseTest.class);

    // ─── ExtentReports – shared across all tests in the suite ────────────────
    private static ExtentReports extent;

    // ThreadLocal ensures each test thread has its own ExtentTest node
    private static final ThreadLocal<ExtentTest> extentTestThreadLocal = new ThreadLocal<>();

    private static final DateTimeFormatter TIMESTAMP_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS");

    // ─── @BeforeSuite – runs ONCE before the entire test suite ───────────────

    @BeforeSuite(alwaysRun = true)
    public void setUpSuite() {
        log.info("=== Setting up test suite ===");
        initExtentReports();
    }

    // ─── @BeforeMethod – runs before EACH test method ────────────────────────

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {
        String testName = method.getName();
        log.info("--- Starting test: {} ---", testName);

        // 1. Ensure ExtentReports is ready and create the ExtentTest node up front
        ExtentTest test = createExtentTest(method);

        // 2. Initialise browser separately from navigation
        try {
            initBrowser();
            test.info("Browser initialised (" + ConfigReader.getBrowser() + ").");
        } catch (Exception e) {
            String message = "Browser initialisation failed for '" + testName + "': " + e.getMessage();
            log.error(message, e);
            test.fail(message);
            DriverFactory.quitDriver();
            throw e;
        }

        // 3. Navigate to base URL separately with explicit timeout/error handling
        String baseUrl = ConfigReader.getBaseUrl();
        navigateToBaseUrl(testName, baseUrl, test);
    }

    /** Initialises the WebDriver for the current test thread. */
    protected void initBrowser() {
        DriverFactory.initDriver();
    }

    /**
     * Navigates to the configured base URL. On navigation timeout or browser
     * error, logs a meaningful failure, attempts a screenshot, quits the driver
     * safely so no browser process leaks, and rethrows the genuine exception.
     */
    protected void navigateToBaseUrl(String testName, String baseUrl, ExtentTest test) {
        try {
            getDriver().get(baseUrl);
            log.info("Opened URL: {}", baseUrl);
            if (test != null) {
                test.info("Navigated to: " + baseUrl);
            }
        } catch (TimeoutException e) {
            String message = "Timed out navigating to '" + baseUrl + "' during setup of '"
                + testName + "': " + e.getMessage();
            log.error(message, e);
            recordSetupFailure(testName, message, e, test);
            DriverFactory.quitDriver();
            throw e;
        } catch (WebDriverException e) {
            String message = "WebDriver error navigating to '" + baseUrl + "' during setup of '"
                + testName + "': " + e.getMessage();
            log.error(message, e);
            recordSetupFailure(testName, message, e, test);
            DriverFactory.quitDriver();
            throw e;
        }
    }

    // ─── @AfterMethod – runs after EACH test method ───────────────────────────

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        String testName = result.getMethod().getMethodName();
        ExtentTest test = getTest();
        try {
            if (result.getStatus() == ITestResult.FAILURE) {
                log.error("TEST FAILED: {}", testName);
                String screenshotPath = captureScreenshot(testName);
                if (test != null) {
                    if (screenshotPath != null) {
                        try {
                            test.fail("Test failed – see screenshot below.")
                                .fail(MediaEntityBuilder
                                    .createScreenCaptureFromPath(screenshotPath)
                                    .build());
                        } catch (Exception e) {
                            test.fail("Test failed. Screenshot: " + screenshotPath);
                        }
                    }
                    if (result.getThrowable() != null) {
                        test.log(Status.FAIL, result.getThrowable());
                    } else {
                        test.fail("Test failed without exception details.");
                    }
                }
            } else if (result.getStatus() == ITestResult.SKIP) {
                log.warn("TEST SKIPPED: {}", testName);
                if (test != null) {
                    Throwable throwable = result.getThrowable();
                    if (throwable != null) {
                        test.skip("Test was skipped: " + throwable);
                    } else {
                        test.skip("Test was skipped (likely due to setup failure).");
                    }
                }
            } else {
                log.info("TEST PASSED: {}", testName);
                captureScreenshot(testName);
                if (test != null) {
                    test.pass("Test passed successfully.");
                }
            }
        } catch (Exception e) {
            log.error("Unexpected error while recording test status in tearDown for '{}': {}",
                testName, e.getMessage(), e);
        } finally {
            flushExtentQuietly();
            DriverFactory.quitDriver();
            extentTestThreadLocal.remove();
            log.info("--- Finished test: {} ---", testName);
        }
    }

    // ─── @AfterSuite – runs ONCE after the entire test suite ─────────────────

    @AfterSuite(alwaysRun = true)
    public void tearDownSuite() {
        flushExtentQuietly();
        log.info("=== Test suite complete. Report: {} ===",
            ConfigReader.getReportPath());
    }

    // ─── Accessors for subclasses ─────────────────────────────────────────────

    /** Returns the WebDriver instance for the current thread. */
    protected WebDriver getDriver() {
        return DriverFactory.getDriver();
    }

    /**
     * Returns the ExtentTest node for the current test method, or {@code null}
     * if no node was created yet.
     */
    protected ExtentTest getTest() {
        return extentTestThreadLocal.get();
    }

    // ─── Screenshot capture ───────────────────────────────────────────────────

    /**
     * Captures a screenshot if enabled and a WebDriver is active for the current thread.
     *
     * @param testName name used in the file name
     * @return absolute path of the saved screenshot, or null if capture failed/unavailable
     */
    protected String captureScreenshot(String testName) {
        if (!ConfigReader.isScreenshotEnabled() || !DriverFactory.hasDriver()) {
            return null;
        }
        try {
            String timestamp = LocalDateTime.now().format(TIMESTAMP_FMT);
            String safeName = testName.replaceAll("[^a-zA-Z0-9_]", "_");
            String fileName = safeName + "_" + timestamp + ".png";

            File screenshotDir = new File(ConfigReader.getScreenshotPath());
            if (!screenshotDir.exists()) {
                screenshotDir.mkdirs();
            }

            File destination = new File(screenshotDir, fileName);
            File source = ((TakesScreenshot) getDriver())
                .getScreenshotAs(OutputType.FILE);
            FileUtils.copyFile(source, destination);

            String absPath = destination.getAbsolutePath();
            log.info("Screenshot saved: {}", absPath);
            return absPath;

        } catch (IOException e) {
            log.error("Failed to save screenshot for test '{}': {}", testName, e.getMessage());
            return null;
        } catch (Exception e) {
            log.error("Screenshot capture error: {}", e.getMessage());
            return null;
        }
    }

    // ─── Internal ExtentReports helpers ───────────────────────────────────────

    private synchronized void initExtentReports() {
        if (extent != null) {
            return;
        }
        String reportPath = ConfigReader.getReportPath();

        File reportFile = new File(reportPath);
        if (reportFile.getParentFile() != null && !reportFile.getParentFile().exists()) {
            reportFile.getParentFile().mkdirs();
        }

        ExtentSparkReporter sparkReporter = new ExtentSparkReporter(reportPath);
        sparkReporter.config().setTheme(Theme.DARK);
        sparkReporter.config().setDocumentTitle("OrangeHRM User Search – Test Report");
        sparkReporter.config().setReportName("Admin User Search Automation");
        sparkReporter.config().setEncoding("UTF-8");

        extent = new ExtentReports();
        extent.attachReporter(sparkReporter);
        extent.setSystemInfo("Application", "OrangeHRM Demo");
        extent.setSystemInfo("URL", ConfigReader.getBaseUrl());
        extent.setSystemInfo("Browser", ConfigReader.getBrowser());
        extent.setSystemInfo("Author", "QA Automation – ITM Mini Project");
        extent.setSystemInfo("Java", System.getProperty("java.version"));

        log.info("ExtentReports initialised. Report will be at: {}", reportPath);
    }

    private ExtentTest createExtentTest(Method method) {
        if (extent == null) {
            initExtentReports();
        }
        ExtentTest test = extent.createTest(
            method.getName(),
            getTestDescription(method));
        extentTestThreadLocal.set(test);
        return test;
    }

    private void recordSetupFailure(String testName, String message, Throwable cause, ExtentTest test) {
        String screenshotPath = captureScreenshot(testName + "_setup_failure");
        if (test != null) {
            if (screenshotPath != null) {
                try {
                    test.fail(message)
                        .fail(MediaEntityBuilder
                            .createScreenCaptureFromPath(screenshotPath)
                            .build());
                } catch (Exception imgEx) {
                    test.fail(message + " (Screenshot: " + screenshotPath + ")");
                }
            } else {
                test.fail(message);
            }
            test.log(Status.FAIL, cause);
        }
    }

    private void flushExtentQuietly() {
        if (extent != null) {
            try {
                extent.flush();
            } catch (Exception e) {
                log.warn("Failed to flush ExtentReports: {}", e.getMessage());
            }
        }
    }

    private String getTestDescription(Method method) {
        org.testng.annotations.Test testAnnotation =
            method.getAnnotation(org.testng.annotations.Test.class);
        if (testAnnotation != null && !testAnnotation.description().isBlank()) {
            return testAnnotation.description();
        }
        return "No description provided.";
    }
}
