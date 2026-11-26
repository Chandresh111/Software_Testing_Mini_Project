package com.itm.selenium.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * WaitUtil
 * ─────────────────────────────────────────────────────────────────────────────
 * Centralised explicit-wait utility. All page objects and test classes use
 * these helpers instead of Thread.sleep(). The timeout is read from
 * config.properties (explicit.wait) so it can be tuned without code changes.
 */
public class WaitUtil {

    private static final Logger log = LogManager.getLogger(WaitUtil.class);
    private static final int TIMEOUT_SECONDS = ConfigReader.getExplicitWait();

    private static final By LOADING_SPINNER = By.cssSelector(".oxd-loading-spinner");
    private static final By TABLE_ROWS = By.cssSelector(".oxd-table-body .oxd-table-row");
    private static final By NO_RECORDS_MSG = By.xpath("//span[normalize-space()='No Records Found']");

    // ─── private constructor – static utility ────────────────────────────────
    private WaitUtil() { }

    // ─── Core wait builders ──────────────────────────────────────────────────

    /** Creates a new WebDriverWait with the configured timeout. */
    public static WebDriverWait getWait(WebDriver driver) {
        return new WebDriverWait(driver, Duration.ofSeconds(TIMEOUT_SECONDS));
    }

    /** Creates a WebDriverWait with a custom timeout (seconds). */
    public static WebDriverWait getWait(WebDriver driver, int seconds) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds));
    }

    // ─── Element-level waits ─────────────────────────────────────────────────

    /** Wait until the element identified by {@code locator} is visible and return it. */
    public static WebElement waitForVisible(WebDriver driver, By locator) {
        log.debug("Waiting for visible: {}", locator);
        return getWait(driver)
            .ignoring(StaleElementReferenceException.class)
            .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /** Wait until the element identified by {@code locator} is clickable and return it. */
    public static WebElement waitForClickable(WebDriver driver, By locator) {
        log.debug("Waiting for clickable: {}", locator);
        return getWait(driver)
            .ignoring(StaleElementReferenceException.class)
            .until(ExpectedConditions.elementToBeClickable(locator));
    }

    /** Wait until the given WebElement is clickable and return it. */
    public static WebElement waitForClickable(WebDriver driver, WebElement element) {
        log.debug("Waiting for element to be clickable.");
        return getWait(driver)
            .ignoring(StaleElementReferenceException.class)
            .until(ExpectedConditions.elementToBeClickable(element));
    }

    /** Wait until a list of elements matched by {@code locator} is visible. */
    public static List<WebElement> waitForAll(WebDriver driver, By locator) {
        log.debug("Waiting for all elements: {}", locator);
        return getWait(driver)
            .ignoring(StaleElementReferenceException.class)
            .until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator));
    }

    /** Wait until at least one element matched by {@code locator} is present in DOM. */
    public static WebElement waitForPresence(WebDriver driver, By locator) {
        log.debug("Waiting for presence: {}", locator);
        return getWait(driver)
            .ignoring(StaleElementReferenceException.class)
            .until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    /** Wait until an overlay/spinner identified by {@code locator} disappears. */
    public static void waitForInvisibility(WebDriver driver, By locator) {
        log.debug("Waiting for invisibility: {}", locator);
        getWait(driver).until(
            ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    /** Wait until the page title contains {@code partialTitle}. */
    public static void waitForTitle(WebDriver driver, String partialTitle) {
        log.debug("Waiting for title containing: {}", partialTitle);
        getWait(driver).until(
            ExpectedConditions.titleContains(partialTitle));
    }

    /** Wait until the current URL contains {@code partialUrl}. */
    public static void waitForUrlContains(WebDriver driver, String partialUrl) {
        log.debug("Waiting for URL containing: {}", partialUrl);
        getWait(driver).until(
            ExpectedConditions.urlContains(partialUrl));
    }

    /** Wait for the page to reach document.readyState === "complete". */
    public static void waitForPageLoad(WebDriver driver) {
        log.debug("Waiting for document.readyState = complete");
        getWait(driver).until((ExpectedCondition<Boolean>) d -> {
            Object state = ((JavascriptExecutor) d)
                .executeScript("return document.readyState");
            return "complete".equals(String.valueOf(state));
        });
    }

    /**
     * Waits for any currently displayed OrangeHRM loading spinner to disappear
     * without wasting time waiting for a spinner to appear when the table is already loaded.
     */
    public static void waitForSpinnerIfPresent(WebDriver driver) {
        getWait(driver).until(
            ExpectedConditions.invisibilityOfElementLocated(LOADING_SPINNER));
    }

    /**
     * Waits for an OrangeHRM asynchronous table load or search operation to finish:
     * briefly checks for the spinner (which clears stale rows in Vue), waits for
     * the spinner to disappear, and waits until either table rows appear or the
     * "No Records Found" message is displayed.
     */
    public static void waitForTableDataLoad(WebDriver driver) {
        try {
            // Brief window to catch the async spinner appearing immediately after a request
            new WebDriverWait(driver, Duration.ofMillis(800))
                .until(ExpectedConditions.visibilityOfElementLocated(LOADING_SPINNER));
        } catch (Exception ignored) {
            // Fast response may have already finished or cleared spinner
        }
        waitForSpinnerIfPresent(driver);
        getWait(driver)
            .ignoring(StaleElementReferenceException.class)
            .until(d -> !d.findElements(TABLE_ROWS).isEmpty()
                     || !d.findElements(NO_RECORDS_MSG).isEmpty());
    }
}
