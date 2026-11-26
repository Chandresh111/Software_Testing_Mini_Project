package com.itm.selenium.pages;

import com.itm.selenium.utils.WaitUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.Platform;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * UserFilterPage
 * ─────────────────────────────────────────────────────────────────────────────
 * Page Object for the search/filter panel on the OrangeHRM System Users page.
 *
 * Responsibilities:
 *   • Interact with all four filter fields (Username, User Role, Employee Name,
 *     Status) using verified locators.
 *   • Click Search and Reset, and wait cleanly for async updates.
 *   • Handle custom Vue.js dropdowns and the Employee Name autocomplete.
 *   • Read back filter field values to verify Reset / clear operations.
 */
public class UserFilterPage {

    private static final Logger log = LogManager.getLogger(UserFilterPage.class);
    private final WebDriver driver;

    // ─── Locators (verified against live OrangeHRM DOM) ──────────────────────

    /**
     * Username filter text input.
     * Uses contains(@class,'oxd-input') instead of exact @class='oxd-input oxd-input--active'
     * because Vue swaps '--active' to '--focus' when the field has focus.
     */
    private static final By USERNAME_INPUT =
        By.xpath("//div[contains(@class,'oxd-input-group')][.//label[normalize-space()='Username']]//input");

    /** User Role custom dropdown trigger */
    private static final By USER_ROLE_DROPDOWN =
        By.xpath("//div[contains(@class,'oxd-input-group')][.//label[normalize-space()='User Role']]//div[contains(@class,'oxd-select-text')]");

    /** User Role displayed text element */
    private static final By USER_ROLE_VALUE =
        By.xpath("//div[contains(@class,'oxd-input-group')][.//label[normalize-space()='User Role']]//div[contains(@class,'oxd-select-text-input')]");

    /** Employee Name autocomplete text input */
    private static final By EMPLOYEE_NAME_INPUT =
        By.xpath("//div[contains(@class,'oxd-input-group')][.//label[normalize-space()='Employee Name']]//input[@placeholder='Type for hints...']");

    /** Status custom dropdown trigger */
    private static final By STATUS_DROPDOWN =
        By.xpath("//div[contains(@class,'oxd-input-group')][.//label[normalize-space()='Status']]//div[contains(@class,'oxd-select-text')]");

    /** Status displayed text element */
    private static final By STATUS_VALUE =
        By.xpath("//div[contains(@class,'oxd-input-group')][.//label[normalize-space()='Status']]//div[contains(@class,'oxd-select-text-input')]");

    /** Search button (type="submit", text="Search") */
    private static final By SEARCH_BUTTON =
        By.xpath("//div[contains(@class,'oxd-form-actions')]//button[@type='submit']");

    /**
     * Reset button.
     * Note: Live OrangeHRM DOM uses type="button" (NOT type="reset").
     */
    private static final By RESET_BUTTON =
        By.xpath("//div[contains(@class,'oxd-form-actions')]//button[normalize-space()='Reset']");

    /** Open custom dropdown options */
    private static final By DROPDOWN_OPTIONS =
        By.cssSelector("div[role='listbox'] .oxd-select-option, .oxd-select-dropdown .oxd-select-option");

    /** Autocomplete suggestion options */
    private static final By AUTOCOMPLETE_OPTIONS =
        By.cssSelector(".oxd-autocomplete-dropdown .oxd-autocomplete-option");

    // ─── Constructor ─────────────────────────────────────────────────────────

    public UserFilterPage(WebDriver driver) {
        this.driver = driver;
    }

    // ─── Filter field interactions ────────────────────────────────────────────

    /**
     * Types a username into the Username filter field.
     *
     * @param username the username string to search for
     */
    public void enterUsername(String username) {
        log.info("Entering username filter: '{}'", username);
        WebElement input = WaitUtil.waitForClickable(driver, USERNAME_INPUT);
        clearInputField(input);
        input.sendKeys(username);
    }

    /**
     * Selects a User Role from the custom Vue.js dropdown.
     *
     * @param role the role text to select, e.g. "Admin" or "ESS"
     */
    public void selectUserRole(String role) {
        log.info("Selecting User Role: '{}'", role);
        WaitUtil.waitForClickable(driver, USER_ROLE_DROPDOWN).click();
        selectDropdownOption(role);
    }

    /**
     * Types an employee name into the autocomplete field, waits for the async
     * search to finish (ignoring the temporary "Searching...." placeholder),
     * clicks the first matching employee suggestion, and returns its exact text.
     *
     * @param employeeName employee name or prefix to type
     * @return the selected employee suggestion text
     */
    public String enterEmployeeName(String employeeName) {
        log.info("Entering Employee Name filter: '{}'", employeeName);
        WebElement input = WaitUtil.waitForClickable(driver, EMPLOYEE_NAME_INPUT);
        clearInputField(input);
        input.sendKeys(employeeName);

        log.debug("Waiting for autocomplete suggestions (excluding 'Searching....')…");
        WaitUtil.getWait(driver).until(d -> {
            List<WebElement> opts = d.findElements(AUTOCOMPLETE_OPTIONS);
            return opts.stream().anyMatch(o -> {
                String text = o.getText().trim();
                return !text.isEmpty() && !text.startsWith("Searching");
            });
        });

        List<WebElement> options = driver.findElements(AUTOCOMPLETE_OPTIONS);
        for (WebElement option : options) {
            String text = option.getText().trim();
            if (text.isEmpty() || text.startsWith("Searching")) {
                continue;
            }
            if (text.equalsIgnoreCase("No Records Found")) {
                throw new RuntimeException(
                    "No autocomplete employee records found for: '" + employeeName + "'");
            }
            log.info("Selecting autocomplete suggestion: '{}'", text);
            WaitUtil.waitForClickable(driver, option).click();
            return text;
        }

        throw new RuntimeException(
            "No valid autocomplete suggestions appeared for: '" + employeeName + "'");
    }

    /**
     * Selects a Status from the custom Vue.js dropdown.
     *
     * @param status the status text: "Enabled" or "Disabled"
     */
    public void selectStatus(String status) {
        log.info("Selecting Status: '{}'", status);
        WaitUtil.waitForClickable(driver, STATUS_DROPDOWN).click();
        selectDropdownOption(status);
    }

    /**
     * Clicks the Search button and waits for the async results update to finish.
     */
    public void clickSearch() {
        log.info("Clicking Search button.");
        WaitUtil.waitForClickable(driver, SEARCH_BUTTON).click();
        WaitUtil.waitForTableDataLoad(driver);
        log.info("Search completed.");
    }

    /**
     * Clicks the Reset button and waits for filter fields to reset and
     * the table to reload its unfiltered state.
     */
    public void clickReset() {
        log.info("Clicking Reset button.");
        WaitUtil.waitForClickable(driver, RESET_BUTTON).click();
        WaitUtil.waitForTableDataLoad(driver);
        log.info("Filters reset.");
    }

    /**
     * Clears the Username filter field directly.
     */
    public void clearUsernameFilter() {
        log.info("Clearing Username filter field.");
        WebElement input = WaitUtil.waitForClickable(driver, USERNAME_INPUT);
        clearInputField(input);
    }

    /**
     * Clears all applied filters by resetting the filter form.
     */
    public void clearFilters() {
        clickReset();
    }

    /**
     * Checks whether all four filter fields are visible on the page.
     */
    public boolean areAllFilterFieldsDisplayed() {
        try {
            return WaitUtil.waitForVisible(driver, USERNAME_INPUT).isDisplayed()
                && WaitUtil.waitForVisible(driver, USER_ROLE_DROPDOWN).isDisplayed()
                && WaitUtil.waitForVisible(driver, EMPLOYEE_NAME_INPUT).isDisplayed()
                && WaitUtil.waitForVisible(driver, STATUS_DROPDOWN).isDisplayed();
        } catch (Exception e) {
            log.warn("One or more filter fields not visible: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves the current live value of the Username filter field.
     */
    public String getUsernameFilterValue() {
        WebElement input = WaitUtil.waitForVisible(driver, USERNAME_INPUT);
        String value = input.getDomProperty("value");
        return value == null ? "" : value;
    }

    /**
     * Retrieves the currently displayed text in the User Role dropdown
     * (e.g., "-- Select --", "Admin", "ESS").
     */
    public String getUserRoleFilterValue() {
        return WaitUtil.waitForVisible(driver, USER_ROLE_VALUE).getText().trim();
    }

    /**
     * Retrieves the current live value of the Employee Name autocomplete field.
     */
    public String getEmployeeNameFilterValue() {
        WebElement input = WaitUtil.waitForVisible(driver, EMPLOYEE_NAME_INPUT);
        String value = input.getDomProperty("value");
        return value == null ? "" : value;
    }

    /**
     * Retrieves the currently displayed text in the Status dropdown
     * (e.g., "-- Select --", "Enabled", "Disabled").
     */
    public String getStatusFilterValue() {
        return WaitUtil.waitForVisible(driver, STATUS_VALUE).getText().trim();
    }

    // ─── Composite search helpers ─────────────────────────────────────────────

    public void searchByUsername(String username) {
        enterUsername(username);
        clickSearch();
    }

    public void searchByUserRole(String role) {
        selectUserRole(role);
        clickSearch();
    }

    public String searchByEmployeeName(String employeeName) {
        String selected = enterEmployeeName(employeeName);
        clickSearch();
        return selected;
    }

    public void searchByStatus(String status) {
        selectStatus(status);
        clickSearch();
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    /**
     * Clears an input reliably across OSes (Mac Cmd+A vs Ctrl+A) so Vue
     * reactivity picks up the cleared value.
     */
    private void clearInputField(WebElement input) {
        input.clear();
        String existing = input.getDomProperty("value");
        if (existing != null && !existing.isEmpty()) {
            Keys modifier = Platform.getCurrent().is(Platform.MAC) ? Keys.COMMAND : Keys.CONTROL;
            input.sendKeys(Keys.chord(modifier, "a"), Keys.BACK_SPACE);
        }
    }

    /**
     * Waits for the custom Vue dropdown option list to appear, then clicks
     * the item whose text matches {@code optionText} (case-insensitive).
     */
    private void selectDropdownOption(String optionText) {
        log.debug("Looking for dropdown option: '{}'", optionText);

        WaitUtil.getWait(driver).until(
            ExpectedConditions.visibilityOfElementLocated(DROPDOWN_OPTIONS));

        List<WebElement> options = driver.findElements(DROPDOWN_OPTIONS);
        log.debug("Found {} dropdown options.", options.size());

        for (WebElement option : options) {
            String text = option.getText().trim();
            if (text.equalsIgnoreCase(optionText)) {
                log.info("Clicking dropdown option: '{}'", text);
                WaitUtil.waitForClickable(driver, option).click();
                return;
            }
        }

        throw new RuntimeException(
            "Dropdown option not found: '" + optionText + "'. Available: " +
            options.stream().map(e -> e.getText().trim()).toList());
    }
}
