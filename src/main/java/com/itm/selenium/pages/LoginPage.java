package com.itm.selenium.pages;

import com.itm.selenium.utils.WaitUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * LoginPage
 * ─────────────────────────────────────────────────────────────────────────────
 * Page Object for the OrangeHRM login screen.
 * URL: https://opensource-demo.orangehrmlive.com/web/index.php/auth/login
 *
 * Locators are based on live DOM inspection of the application.
 */
public class LoginPage {

    private static final Logger log = LogManager.getLogger(LoginPage.class);
    private final WebDriver driver;

    // ─── Locators (verified against live DOM) ────────────────────────────────

    /** Login form title "Login" – confirms page has loaded */
    private static final By LOGIN_PAGE_TITLE =
        By.cssSelector(".orangehrm-login-title");

    /** Username text input */
    private static final By USERNAME_INPUT =
        By.name("username");

    /** Password text input */
    private static final By PASSWORD_INPUT =
        By.name("password");

    /** Submit / Login button */
    private static final By LOGIN_BUTTON =
        By.cssSelector("button[type='submit']");

    /** Dashboard heading – confirms successful login */
    private static final By DASHBOARD_HEADING =
        By.xpath("//h6[normalize-space()='Dashboard']");

    /** Error message shown when credentials are invalid */
    private static final By ERROR_MESSAGE =
        By.cssSelector(".oxd-alert-content-text");

    // ─── Constructor ─────────────────────────────────────────────────────────

    public LoginPage(WebDriver driver) {
        this.driver = driver;
    }

    // ─── Page Actions ─────────────────────────────────────────────────────────

    /**
     * Types the username into the Username field.
     *
     * @param username value to enter
     */
    public void enterUsername(String username) {
        log.info("Entering username: {}", username);
        WebElement field = WaitUtil.waitForVisible(driver, USERNAME_INPUT);
        field.clear();
        field.sendKeys(username);
    }

    /**
     * Types the password into the Password field.
     *
     * @param password value to enter
     */
    public void enterPassword(String password) {
        log.info("Entering password.");
        WebElement field = WaitUtil.waitForVisible(driver, PASSWORD_INPUT);
        field.clear();
        field.sendKeys(password);
    }

    /** Clicks the Login / Submit button. */
    public void clickLogin() {
        log.info("Clicking Login button.");
        WaitUtil.waitForClickable(driver, LOGIN_BUTTON).click();
    }

    /**
     * Fills credentials, submits the login form, and waits until either the
     * Dashboard loads (authenticated) or an authentication error alert appears.
     * Waiting here prevents post-login navigation race conditions.
     *
     * @param username login username
     * @param password login password
     */
    public void login(String username, String password) {
        enterUsername(username);
        enterPassword(password);
        clickLogin();
        waitForLoginOutcome();
    }

    /**
     * Waits until the login request settles into either the Dashboard or an error alert.
     */
    private void waitForLoginOutcome() {
        WaitUtil.getWait(driver).until(d ->
            !d.findElements(DASHBOARD_HEADING).isEmpty()
            || !d.findElements(ERROR_MESSAGE).isEmpty()
        );
        if (!driver.findElements(ERROR_MESSAGE).isEmpty()) {
            String err = driver.findElement(ERROR_MESSAGE).getText().trim();
            log.error("Login failed with alert: {}", err);
        } else {
            log.info("Login completed and Dashboard is displayed.");
        }
    }

    // ─── Verification helpers ─────────────────────────────────────────────────

    /**
     * Returns {@code true} if the login page title element is present.
     */
    public boolean isLoginPageDisplayed() {
        try {
            WaitUtil.waitForVisible(driver, LOGIN_PAGE_TITLE);
            log.info("Login page is displayed.");
            return true;
        } catch (Exception e) {
            log.warn("Login page title not found: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Returns {@code true} when the Dashboard heading appears after login,
     * confirming that authentication succeeded.
     */
    public boolean isDashboardDisplayed() {
        try {
            WaitUtil.waitForVisible(driver, DASHBOARD_HEADING);
            log.info("Dashboard is displayed – login successful.");
            return true;
        } catch (Exception e) {
            log.warn("Dashboard heading not found after login: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Returns the error message text shown when login fails.
     * Returns an empty string if no error element is present.
     */
    public String getErrorMessage() {
        try {
            String msg = WaitUtil.waitForVisible(driver, ERROR_MESSAGE).getText();
            log.info("Error message displayed: {}", msg);
            return msg;
        } catch (Exception e) {
            return "";
        }
    }

    /** Returns the current page title from the browser tab. */
    public String getPageTitle() {
        return driver.getTitle();
    }
}
