package com.itm.selenium.pages;

import com.itm.selenium.utils.WaitUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.ArrayList;
import java.util.List;

/**
 * UserResultPage
 * ─────────────────────────────────────────────────────────────────────────────
 * Page Object for the search results table on the OrangeHRM System Users page.
 *
 * DOM notes (verified against live OrangeHRM):
 *   .oxd-table                                 – outer container
 *   .oxd-table-header .oxd-table-header-cell   – header cells (text is a direct
 *                                                text node inside the cell div)
 *   .oxd-table-body .oxd-table-row             – data rows
 *   .oxd-table-cell                            – individual cell within a row
 *
 * Column order (0-indexed):
 *   0 → Checkbox
 *   1 → Username
 *   2 → User Role
 *   3 → Employee Name
 *   4 → Status
 *   5 → Actions
 */
public class UserResultPage {

    private static final Logger log = LogManager.getLogger(UserResultPage.class);
    private final WebDriver driver;

    // ─── Locators ─────────────────────────────────────────────────────────────

    /** Outer table container */
    private static final By TABLE_CONTAINER =
        By.cssSelector(".oxd-table");

    /**
     * Header cells inside .oxd-table-header.
     * Note: Header text ("Username", "User Role", etc.) is directly inside
     * .oxd-table-header-cell, NOT inside a <span>.
     */
    private static final By TABLE_HEADER_CELLS =
        By.cssSelector(".oxd-table-header .oxd-table-header-cell");

    /** Data rows inside the table body (excludes the header row). */
    private static final By TABLE_ROWS =
        By.cssSelector(".oxd-table-body .oxd-table-row");

    /** Cells within a single row. */
    private static final By ROW_CELLS =
        By.cssSelector(".oxd-table-cell");

    /** "No Records Found" span shown when a search returns 0 rows. */
    private static final By NO_RECORDS_MSG =
        By.xpath("//span[normalize-space()='No Records Found']");

    /** Records count label above the table, e.g. "(8) Records Found" or "No Records Found". */
    private static final By RECORDS_FOUND_LABEL =
        By.cssSelector(".orangehrm-horizontal-padding span.oxd-text--span");

    // Column index constants (0-based, counting .oxd-table-cell elements in a row)
    private static final int COL_USERNAME      = 1;
    private static final int COL_USER_ROLE     = 2;
    private static final int COL_EMPLOYEE_NAME = 3;
    private static final int COL_STATUS        = 4;

    // ─── Constructor ─────────────────────────────────────────────────────────

    public UserResultPage(WebDriver driver) {
        this.driver = driver;
    }

    // ─── Verification helpers ─────────────────────────────────────────────────

    /**
     * Returns {@code true} when the results table container is visible.
     */
    public boolean isResultsTableDisplayed() {
        try {
            WaitUtil.waitForVisible(driver, TABLE_CONTAINER);
            log.info("Results table is displayed.");
            return true;
        } catch (Exception e) {
            log.warn("Results table not found: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Waits for any active spinner to disappear and ensures table rows or
     * "No Records Found" are rendered before reading results.
     */
    public void waitForResultsToLoad() {
        WaitUtil.waitForSpinnerIfPresent(driver);
        WaitUtil.waitForVisible(driver, TABLE_CONTAINER);
        WaitUtil.getWait(driver).until(d ->
            !d.findElements(TABLE_ROWS).isEmpty()
            || !d.findElements(NO_RECORDS_MSG).isEmpty());
    }

    /**
     * Returns {@code true} when the "No Records Found" message is visible.
     */
    public boolean isNoRecordsMessageDisplayed() {
        try {
            WaitUtil.getWait(driver).until(
                ExpectedConditions.visibilityOfElementLocated(NO_RECORDS_MSG));
            log.info("'No Records Found' message is displayed.");
            return true;
        } catch (Exception e) {
            log.debug("'No Records Found' message is NOT displayed.");
            return false;
        }
    }

    /**
     * Returns the records summary text shown above the table (e.g., "(8) Records Found"
     * or "No Records Found"), or empty string if absent.
     */
    public String getRecordsFoundText() {
        try {
            List<WebElement> spans = driver.findElements(RECORDS_FOUND_LABEL);
            for (WebElement span : spans) {
                String text = span.getText().trim();
                if (!text.isEmpty()) {
                    return text;
                }
            }
        } catch (Exception e) {
            log.debug("Could not read records summary label: {}", e.getMessage());
        }
        return "";
    }

    // ─── Header reading ───────────────────────────────────────────────────────

    /**
     * Returns the list of visible column header texts in the table
     * (excluding blank checkbox header).
     */
    public List<String> getTableHeaders() {
        log.info("Reading table column headers.");
        waitForResultsToLoad();

        List<String> headers = new ArrayList<>();
        List<WebElement> headerCells = WaitUtil.waitForAll(driver, TABLE_HEADER_CELLS);

        for (WebElement cell : headerCells) {
            // getText() returns only visible text (hidden sort dropdown items are excluded)
            String text = cell.getText().trim();
            if (!text.isEmpty()) {
                headers.add(text);
            }
        }

        log.info("Headers found: {}", headers);
        return headers;
    }

    // ─── Row reading ──────────────────────────────────────────────────────────

    /**
     * Returns all data rows as a list of {@link UserRow} value objects.
     * Safely returns an empty list when "No Records Found" is displayed.
     */
    public List<UserRow> getAllRows() {
        log.info("Reading all result rows from the table.");
        waitForResultsToLoad();

        List<UserRow> rows = new ArrayList<>();
        if (!driver.findElements(NO_RECORDS_MSG).isEmpty()
                && driver.findElements(TABLE_ROWS).isEmpty()) {
            log.info("No records present in table body.");
            return rows;
        }

        List<WebElement> rowElements = driver.findElements(TABLE_ROWS);
        log.info("Total rows found in table body: {}", rowElements.size());

        for (WebElement row : rowElements) {
            List<WebElement> cells = row.findElements(ROW_CELLS);
            if (cells.size() < 5) {
                log.debug("Skipping row with {} cells (insufficient).", cells.size());
                continue;
            }
            String username     = cells.get(COL_USERNAME).getText().trim();
            String userRole     = cells.get(COL_USER_ROLE).getText().trim();
            String employeeName = cells.get(COL_EMPLOYEE_NAME).getText().trim();
            String status       = cells.get(COL_STATUS).getText().trim();

            rows.add(new UserRow(username, userRole, employeeName, status));
        }

        log.info("Total readable rows: {}", rows.size());
        return rows;
    }

    /**
     * Returns all usernames visible in the results table.
     */
    public List<String> getAllUsernames() {
        List<String> usernames = new ArrayList<>();
        for (UserRow row : getAllRows()) {
            usernames.add(row.username());
        }
        log.info("Usernames in results: {}", usernames);
        return usernames;
    }

    /**
     * Returns {@code true} when at least one row has a matching username (case-insensitive).
     */
    public boolean isUsernamePresent(String username) {
        boolean found = getAllUsernames().stream()
            .anyMatch(u -> u.equalsIgnoreCase(username));
        log.info("Username '{}' present in results: {}", username, found);
        return found;
    }

    /**
     * Returns the count of visible data rows.
     */
    public int getRowCount() {
        int count = getAllRows().size();
        log.info("Result row count: {}", count);
        return count;
    }

    /**
     * Returns {@code true} when every row's User Role matches {@code expectedRole}.
     */
    public boolean allRowsHaveRole(String expectedRole) {
        List<UserRow> rows = getAllRows();
        if (rows.isEmpty()) return false;
        boolean result = rows.stream()
            .allMatch(r -> r.userRole().equalsIgnoreCase(expectedRole));
        log.info("All rows have role '{}': {}", expectedRole, result);
        return result;
    }

    /**
     * Returns {@code true} when every row's Status matches {@code expectedStatus}.
     */
    public boolean allRowsHaveStatus(String expectedStatus) {
        List<UserRow> rows = getAllRows();
        if (rows.isEmpty()) return false;
        boolean result = rows.stream()
            .allMatch(r -> r.status().equalsIgnoreCase(expectedStatus));
        log.info("All rows have status '{}': {}", expectedStatus, result);
        return result;
    }

    /**
     * Returns {@code true} when every row's Employee Name matches the expected
     * employee name (case-insensitive).
     *
     * <p>OrangeHRM's autocomplete displays "First Middle Last" while the System Users
     * results table displays "First Last" (omitting the middle name). Therefore, a
     * row matches if it matches directly or if every word in the table's employee
     * name appears in order within {@code expectedEmployeeName} (matching first
     * and last name tokens).</p>
     */
    public boolean allRowsMatchEmployeeName(String expectedEmployeeName) {
        List<UserRow> rows = getAllRows();
        if (rows.isEmpty() || expectedEmployeeName == null || expectedEmployeeName.isBlank()) {
            return false;
        }
        String target = expectedEmployeeName.trim().toLowerCase();
        String[] expectedTokens = target.split("\\s+");

        boolean result = rows.stream().allMatch(r -> {
            String rowName = r.employeeName().trim().toLowerCase();
            if (rowName.isEmpty()) {
                return false;
            }
            if (rowName.equals(target) || rowName.contains(target) || target.contains(rowName)) {
                return true;
            }
            String[] rowTokens = rowName.split("\\s+");
            int idx = 0;
            for (String expectedToken : expectedTokens) {
                if (idx < rowTokens.length && rowTokens[idx].equals(expectedToken)) {
                    idx++;
                }
            }
            return idx == rowTokens.length
                && rowTokens[0].equals(expectedTokens[0])
                && rowTokens[rowTokens.length - 1].equals(expectedTokens[expectedTokens.length - 1]);
        });
        log.info("All rows match employee '{}': {}", expectedEmployeeName, result);
        return result;
    }

    /**
     * Returns {@code true} when at least one row's Employee Name contains
     * the given text (case-insensitive).
     */
    public boolean isEmployeeNamePresent(String employeeName) {
        String target = employeeName.trim().toLowerCase();
        boolean found = getAllRows().stream()
            .anyMatch(r -> r.employeeName().toLowerCase().contains(target));
        log.info("Employee name containing '{}' present: {}", employeeName, found);
        return found;
    }

    // ─── Inner value-object ───────────────────────────────────────────────────

    public record UserRow(
        String username,
        String userRole,
        String employeeName,
        String status
    ) {
        @Override
        public String toString() {
            return String.format("[username='%s', role='%s', employee='%s', status='%s']",
                username, userRole, employeeName, status);
        }
    }
}
