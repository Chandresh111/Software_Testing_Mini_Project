package com.itm.selenium.pages;

import com.itm.selenium.utils.WaitUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * UserSearchPage
 * ─────────────────────────────────────────────────────────────────────────────
 * Represents the OrangeHRM "System Users" landing page reached via
 * Admin → User Management → Users.
 *
 * Responsibilities:
 *   • Navigate to the Admin module.
 *   • Open User Management → Users.
 *   • Verify that the System Users page and initial table data have loaded.
 *   • Provide access to UserFilterPage and UserResultPage.
 */
public class UserSearchPage {

    private static final Logger log = LogManager.getLogger(UserSearchPage.class);
    private final WebDriver driver;

    // ─── Locators (verified against live OrangeHRM DOM) ──────────────────────

    /**
     * "Admin" link in the left-side navigation menu.
     * Targets the <a> element via href to avoid matching text elsewhere on the page.
     */
    private static final By ADMIN_MENU_LINK =
        By.cssSelector("aside a[href*='viewAdminModule']");

    /**
     * "User Management" tab in the Admin topbar menu.
     */
    private static final By USER_MANAGEMENT_MENU =
        By.xpath("//nav[@aria-label='Topbar Menu']//span[normalize-space()='User Management']");

    /**
     * "Users" link inside the User Management dropdown.
     */
    private static final By USERS_MENU_ITEM =
        By.xpath("//nav[@aria-label='Topbar Menu']//a[normalize-space()='Users']");

    /**
     * Page heading "System Users" – rendered as <h5 class="oxd-text oxd-text--h5 oxd-table-filter-title">.
     */
    private static final By PAGE_HEADING =
        By.cssSelector(".oxd-table-filter-header-title .oxd-table-filter-title");

    /**
     * Filter form container – confirms filter controls are rendered.
     */
    private static final By FILTER_CONTAINER =
        By.cssSelector(".oxd-table-filter");

    /**
     * "Add" button – secondary confirmation that the System Users view is active.
     */
    private static final By ADD_USER_BUTTON =
        By.xpath("//button[contains(@class,'oxd-button') and normalize-space()='Add']");

    // ─── Constructor ─────────────────────────────────────────────────────────

    public UserSearchPage(WebDriver driver) {
        this.driver = driver;
    }

    // ─── Navigation ───────────────────────────────────────────────────────────

    /**
     * Navigates from the authenticated session to Admin → User Management → Users
     * using the application's navigation UI, and waits for both the System Users
     * heading and the initial user table load to complete before returning.
     */
    public void navigateToUserManagement() {
        log.info("Navigating to Admin → User Management → Users.");

        // 1. Click Admin in the left sidebar (opens Admin / User Management / Users)
        WaitUtil.waitForClickable(driver, ADMIN_MENU_LINK).click();
        WaitUtil.waitForUrlContains(driver, "admin/viewSystemUsers");

        // 2. Also open User Management → Users menu if not already active/to satisfy full flow
        try {
            WaitUtil.waitForClickable(driver, USER_MANAGEMENT_MENU).click();
            WaitUtil.waitForClickable(driver, USERS_MENU_ITEM).click();
        } catch (Exception e) {
            log.debug("Topbar User Management menu click skipped (already on Users page): {}", e.getMessage());
        }

        waitForPageToLoad();
        log.info("System Users page and initial table loaded successfully.");
    }

    /**
     * Directly navigates to the System Users URL after authentication and
     * waits for the page and initial table data to finish loading.
     */
    public void navigateDirectly() {
        String directUrl =
            "https://opensource-demo.orangehrmlive.com/web/index.php/admin/viewSystemUsers";
        log.info("Navigating directly to System Users page: {}", directUrl);
        driver.get(directUrl);
        WaitUtil.waitForUrlContains(driver, "viewSystemUsers");
        waitForPageToLoad();
        log.info("System Users page loaded via direct URL.");
    }

    /**
     * Waits until the System Users heading, filter panel, and initial results
     * table fetch have all completed so subsequent filter actions do not race
     * with the initial GET /api/v2/admin/users request.
     */
    public void waitForPageToLoad() {
        WaitUtil.waitForVisible(driver, PAGE_HEADING);
        WaitUtil.waitForVisible(driver, FILTER_CONTAINER);
        WaitUtil.waitForTableDataLoad(driver);
    }

    // ─── Verification helpers ─────────────────────────────────────────────────

    /**
     * Returns {@code true} when the "System Users" heading and filter panel are visible.
     */
    public boolean isUserManagementPageDisplayed() {
        try {
            WebElement heading = WaitUtil.waitForVisible(driver, PAGE_HEADING);
            boolean displayed = heading.isDisplayed()
                && driver.getCurrentUrl().contains("viewSystemUsers");
            log.info("User Management page displayed: {}", displayed);
            return displayed;
        } catch (Exception e) {
            log.warn("User Management page heading not found: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Returns the visible page heading text ("System Users").
     */
    public String getPageHeading() {
        try {
            String text = WaitUtil.waitForVisible(driver, PAGE_HEADING).getText().trim();
            log.info("Page heading: {}", text);
            return text;
        } catch (Exception e) {
            log.warn("Could not read page heading: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Returns {@code true} when the "Add" button is visible.
     */
    public boolean isAddButtonDisplayed() {
        try {
            return WaitUtil.waitForVisible(driver, ADD_USER_BUTTON).isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /** Returns a {@link UserFilterPage} instance for the current driver. */
    public UserFilterPage getFilterPage() {
        return new UserFilterPage(driver);
    }

    /** Returns a {@link UserResultPage} instance for the current driver. */
    public UserResultPage getResultPage() {
        return new UserResultPage(driver);
    }
}
