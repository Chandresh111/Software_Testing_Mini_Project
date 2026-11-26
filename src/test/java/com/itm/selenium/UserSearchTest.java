package com.itm.selenium;

import com.itm.selenium.base.BaseTest;
import com.itm.selenium.pages.LoginPage;
import com.itm.selenium.pages.UserFilterPage;
import com.itm.selenium.pages.UserResultPage;
import com.itm.selenium.pages.UserSearchPage;
import com.itm.selenium.utils.ConfigReader;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * UserSearchTest
 * ─────────────────────────────────────────────────────────────────────────────
 * TestNG test class covering the OrangeHRM Admin → User Management → Users
 * (User Search) module.
 *
 * Test Scenarios:
 *   Test 01 – Verify Admin Login
 *   Test 02 – Verify Admin User Search Page
 *   Test 03 – Search by Username
 *   Test 04 – Search by User Role
 *   Test 05 – Search by Employee Name (autocomplete)
 *   Test 06 – Search by Status
 *   Test 07 – Combined Filters Search
 *   Test 08 – Reset Filters
 *   Test 09 – Search for Non-Existing User
 *   Test 10 – Verify Results Table Structure
 */
public class UserSearchTest extends BaseTest {

    // ─── Helper: login with configured credentials ────────────────────────────

    /**
     * Performs login using credentials from config.properties and verifies
     * the Dashboard loads before returning.
     */
    private LoginPage doLogin() {
        LoginPage loginPage = new LoginPage(getDriver());
        loginPage.login(ConfigReader.getUsername(), ConfigReader.getPassword());
        if (!loginPage.isDashboardDisplayed()) {
            Assert.fail("Login failed – Dashboard did not appear. Error: " + loginPage.getErrorMessage());
        }
        return loginPage;
    }

    /**
     * Logs in, confirms Dashboard is loaded, and navigates to
     * Admin → User Management → Users.
     */
    private UserSearchPage loginAndGoToUserSearch() {
        doLogin();
        UserSearchPage searchPage = new UserSearchPage(getDriver());
        searchPage.navigateToUserManagement();
        return searchPage;
    }

    // =========================================================================
    // TEST 01: Verify Admin Login
    // =========================================================================

    @Test(
        priority = 1,
        description = "Verify that the admin can log in with valid credentials " +
                      "and the Dashboard is displayed after successful authentication."
    )
    public void test01_verifyAdminLogin() {
        log.info("=== TEST 01: Verify Admin Login ===");
        getTest().info("Step 1: Opening OrangeHRM login page.");

        LoginPage loginPage = new LoginPage(getDriver());

        boolean loginPageDisplayed = loginPage.isLoginPageDisplayed();
        getTest().info("Login page displayed: " + loginPageDisplayed);
        Assert.assertTrue(loginPageDisplayed,
            "Login page should be displayed when application opens.");

        getTest().info("Step 2: Entering valid credentials and clicking Login.");
        loginPage.login(ConfigReader.getUsername(), ConfigReader.getPassword());

        getTest().info("Step 3: Verifying Dashboard is displayed after login.");
        boolean dashboardDisplayed = loginPage.isDashboardDisplayed();
        Assert.assertTrue(dashboardDisplayed,
            "Dashboard should be displayed after successful login with valid credentials.");

        getTest().pass("Admin login verified successfully. Dashboard is visible.");
        log.info("TEST 01 PASSED: Admin login successful.");
    }

    // =========================================================================
    // TEST 02: Verify Admin User Search Page
    // =========================================================================

    @Test(
        priority = 2,
        description = "Verify that navigating to Admin → User Management → Users " +
                      "loads the System Users page with the expected heading and filter fields."
    )
    public void test02_verifyUserSearchPage() {
        log.info("=== TEST 02: Verify Admin User Search Page ===");
        getTest().info("Step 1: Logging in and navigating to Admin → User Management → Users.");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 2: Verifying page heading is 'System Users'.");
        String heading = searchPage.getPageHeading();
        getTest().info("Page heading returned: '" + heading + "'");
        Assert.assertEquals(heading, "System Users",
            "Page heading should be 'System Users'.");

        getTest().info("Step 3: Verifying User Management page and all filter fields are displayed.");
        Assert.assertTrue(searchPage.isUserManagementPageDisplayed(),
            "User Management page should be displayed.");
        Assert.assertTrue(filterPage.areAllFilterFieldsDisplayed(),
            "All four search filter fields (Username, User Role, Employee Name, Status) should be visible.");

        getTest().info("Step 4: Verifying results table is visible.");
        Assert.assertTrue(resultPage.isResultsTableDisplayed(),
            "Results table should be visible on the System Users page.");

        getTest().pass("System Users page verified: heading correct, all filters and table visible.");
        log.info("TEST 02 PASSED.");
    }

    // =========================================================================
    // TEST 03: Search by Username
    // =========================================================================

    @Test(
        priority = 3,
        description = "Enter an existing username in the Username filter, click Search, " +
                      "and verify the returned result matches the searched username."
    )
    public void test03_searchByUsername() {
        log.info("=== TEST 03: Search by Username ===");
        String usernameToSearch = ConfigReader.getExistingUsername();
        getTest().info("Searching for username: '" + usernameToSearch + "'");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 1: Entering username and clicking Search.");
        filterPage.searchByUsername(usernameToSearch);

        getTest().info("Step 2: Verifying search results contain the username.");
        List<UserResultPage.UserRow> rows = resultPage.getAllRows();
        int rowCount = rows.size();
        Assert.assertTrue(rowCount > 0,
            "At least one row should be returned when searching by existing username.");

        boolean usernameFound = resultPage.isUsernamePresent(usernameToSearch);
        Assert.assertTrue(usernameFound,
            "Search results should contain username '" + usernameToSearch + "'.");

        for (UserResultPage.UserRow row : rows) {
            Assert.assertTrue(row.username().equalsIgnoreCase(usernameToSearch),
                "Returned row username should match '" + usernameToSearch + "', but found: " + row);
        }

        getTest().pass("Username search verified: '" + usernameToSearch +
            "' found in " + rowCount + " result(s).");
        log.info("TEST 03 PASSED. Found {} row(s).", rowCount);
    }

    // =========================================================================
    // TEST 04: Search by User Role
    // =========================================================================

    @Test(
        priority = 4,
        description = "Select a User Role from the dropdown, click Search, " +
                      "and verify that all returned records have the selected role."
    )
    public void test04_searchByUserRole() {
        log.info("=== TEST 04: Search by User Role ===");
        String roleToSearch = ConfigReader.getUserRole();
        getTest().info("Searching by User Role: '" + roleToSearch + "'");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 1: Selecting User Role and clicking Search.");
        filterPage.searchByUserRole(roleToSearch);

        getTest().info("Step 2: Verifying all returned rows have role '" + roleToSearch + "'.");
        int rowCount = resultPage.getRowCount();
        Assert.assertTrue(rowCount > 0,
            "Search by role '" + roleToSearch + "' should return at least one result.");

        boolean allMatch = resultPage.allRowsHaveRole(roleToSearch);
        Assert.assertTrue(allMatch,
            "All result rows should have User Role = '" + roleToSearch + "'.");

        getTest().pass("User Role search verified: " + rowCount +
            " row(s) found, all with role '" + roleToSearch + "'.");
        log.info("TEST 04 PASSED. {} row(s) found, all with role '{}'.",
            rowCount, roleToSearch);
    }

    // =========================================================================
    // TEST 05: Search by Employee Name (autocomplete)
    // =========================================================================

    @Test(
        priority = 5,
        description = "Type an existing employee name in the Employee Name autocomplete field, " +
                      "select the valid autocomplete suggestion, click Search, and verify the returned employee name."
    )
    public void test05_searchByEmployeeName() {
        log.info("=== TEST 05: Search by Employee Name ===");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        // Inspect currently available records so the test works reliably even when demo data resets
        List<UserResultPage.UserRow> initialRows = resultPage.getAllRows();
        String employeeToSearch = initialRows.stream()
            .map(UserResultPage.UserRow::employeeName)
            .filter(name -> name != null && !name.isBlank() && !name.equals("-"))
            .findFirst()
            .orElse(ConfigReader.getEmployeeName());

        getTest().info("Step 1: Typing employee name '" + employeeToSearch + "' and selecting autocomplete suggestion.");
        String selectedSuggestion = filterPage.enterEmployeeName(employeeToSearch);
        getTest().info("Selected autocomplete suggestion: '" + selectedSuggestion + "'");

        getTest().info("Step 2: Clicking Search.");
        filterPage.clickSearch();

        getTest().info("Step 3: Verifying search returned results matching employee '" + selectedSuggestion + "'.");
        int rowCount = resultPage.getRowCount();
        Assert.assertTrue(rowCount > 0,
            "Searching by employee name '" + selectedSuggestion + "' should return at least one result.");

            List<UserResultPage.UserRow> actualRows = resultPage.getAllRows();

for (UserResultPage.UserRow row : actualRows) {
    log.info("Employee search returned row: {}", row);
}

Assert.assertTrue(
    resultPage.allRowsMatchEmployeeName(selectedSuggestion),
    "Returned rows should match the selected employee name '" +
    selectedSuggestion + "'."
);
        Assert.assertTrue(resultPage.allRowsMatchEmployeeName(selectedSuggestion),
            "Returned rows should match the selected employee name '" + selectedSuggestion + "'.");

        getTest().pass("Employee Name search verified: " + rowCount +
            " row(s) returned matching '" + selectedSuggestion + "'.");
        log.info("TEST 05 PASSED. {} row(s) returned for '{}'.", rowCount, selectedSuggestion);
    }

    // =========================================================================
    // TEST 06: Search by Status
    // =========================================================================

    @Test(
        priority = 6,
        description = "Select a Status (Enabled/Disabled) from the Status dropdown, " +
                      "click Search, and verify all returned records have the selected status."
    )
    public void test06_searchByStatus() {
        log.info("=== TEST 06: Search by Status ===");
        String statusToSearch = ConfigReader.getStatus();
        getTest().info("Searching by Status: '" + statusToSearch + "'");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 1: Selecting Status and clicking Search.");
        filterPage.searchByStatus(statusToSearch);

        getTest().info("Step 2: Verifying all returned rows have status '" + statusToSearch + "'.");
        int rowCount = resultPage.getRowCount();
        Assert.assertTrue(rowCount > 0,
            "Search by status '" + statusToSearch + "' should return at least one result.");

        boolean allMatch = resultPage.allRowsHaveStatus(statusToSearch);
        Assert.assertTrue(allMatch,
            "All result rows should have Status = '" + statusToSearch + "'.");

        getTest().pass("Status search verified: " + rowCount +
            " row(s) found, all with status '" + statusToSearch + "'.");
        log.info("TEST 06 PASSED. {} row(s) found with status '{}'.",
            rowCount, statusToSearch);
    }

    // =========================================================================
    // TEST 07: Combined Filters Search
    // =========================================================================

    @Test(
        priority = 7,
        description = "Apply multiple filters simultaneously (Username + User Role + Status), " +
                      "click Search, and verify the results satisfy all applied criteria."
    )
    public void test07_combinedFiltersSearch() {
        log.info("=== TEST 07: Combined Filters Search ===");
        String usernameFilter = ConfigReader.getExistingUsername();
        String roleFilter     = ConfigReader.getUserRole();
        String statusFilter   = ConfigReader.getStatus();
        getTest().info("Combined search: username='" + usernameFilter +
            "', role='" + roleFilter + "', status='" + statusFilter + "'");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 1: Entering Username filter: '" + usernameFilter + "'");
        filterPage.enterUsername(usernameFilter);

        getTest().info("Step 2: Selecting User Role: '" + roleFilter + "'");
        filterPage.selectUserRole(roleFilter);

        getTest().info("Step 3: Selecting Status: '" + statusFilter + "'");
        filterPage.selectStatus(statusFilter);

        getTest().info("Step 4: Clicking Search.");
        filterPage.clickSearch();

        List<UserResultPage.UserRow> rows = resultPage.getAllRows();
        int rowCount = rows.size();
        getTest().info("Search returned " + rowCount + " row(s).");

        Assert.assertTrue(rowCount > 0,
            "Combined filter for Admin/Admin/Enabled should return at least one matching row.");
        Assert.assertTrue(resultPage.isUsernamePresent(usernameFilter),
            "Username '" + usernameFilter + "' should appear in combined filter results.");
        Assert.assertTrue(resultPage.allRowsHaveRole(roleFilter),
            "All rows in combined filter results should have role '" + roleFilter + "'.");
        Assert.assertTrue(resultPage.allRowsHaveStatus(statusFilter),
            "All rows in combined filter results should have status '" + statusFilter + "'.");

        getTest().pass("Combined filter verified: " + rowCount +
            " row(s) returned matching username, role, and status filters.");
        log.info("TEST 07 PASSED.");
    }

    // =========================================================================
    // TEST 08: Reset Filters
    // =========================================================================

    @Test(
        priority = 8,
        description = "Enter filter values, click Reset, and verify that all " +
                      "filter fields are cleared back to their default state."
    )
    public void test08_resetFilters() {
        log.info("=== TEST 08: Reset Filters ===");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();

        String testUsername = ConfigReader.getExistingUsername();
        String testRole     = ConfigReader.getUserRole();
        String testStatus   = ConfigReader.getStatus();

        getTest().info("Step 1: Entering filter values (Username, User Role, Status).");
        filterPage.enterUsername(testUsername);
        filterPage.selectUserRole(testRole);
        filterPage.selectStatus(testStatus);

        Assert.assertEquals(filterPage.getUsernameFilterValue(), testUsername,
            "Username filter should contain the entered value before reset.");
        Assert.assertEquals(filterPage.getUserRoleFilterValue(), testRole,
            "User Role dropdown should show '" + testRole + "' before reset.");
        Assert.assertEquals(filterPage.getStatusFilterValue(), testStatus,
            "Status dropdown should show '" + testStatus + "' before reset.");

        getTest().info("Step 2: Clicking Reset button.");
        filterPage.clickReset();

        getTest().info("Step 3: Verifying all filter fields are cleared after Reset.");
        Assert.assertEquals(filterPage.getUsernameFilterValue(), "",
            "Username filter should be empty after clicking Reset.");
        Assert.assertEquals(filterPage.getUserRoleFilterValue(), "-- Select --",
            "User Role dropdown should return to '-- Select --' after clicking Reset.");
        Assert.assertEquals(filterPage.getStatusFilterValue(), "-- Select --",
            "Status dropdown should return to '-- Select --' after clicking Reset.");

        getTest().pass("Reset verified: all filter fields cleared back to default values.");
        log.info("TEST 08 PASSED. Filter reset confirmed.");
    }

    // =========================================================================
    // TEST 09: Search for Non-Existing User
    // =========================================================================

    @Test(
        priority = 9,
        description = "Enter a username that does not exist in the system, " +
                      "click Search, and verify the 'No Records Found' message appears."
    )
    public void test09_searchNonExistingUser() {
        log.info("=== TEST 09: Search for Non-Existing User ===");
        String nonExistentUser = ConfigReader.getNonExistentUsername();
        getTest().info("Searching for non-existent username: '" + nonExistentUser + "'");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserFilterPage filterPage = searchPage.getFilterPage();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 1: Entering non-existent username.");
        filterPage.enterUsername(nonExistentUser);

        getTest().info("Step 2: Clicking Search.");
        filterPage.clickSearch();

        getTest().info("Step 3: Verifying 'No Records Found' message is displayed.");
        boolean noRecordsMsg = resultPage.isNoRecordsMessageDisplayed();
        Assert.assertTrue(noRecordsMsg,
            "Searching for a non-existent username should display 'No Records Found'.");

        int rowCount = resultPage.getRowCount();
        Assert.assertEquals(rowCount, 0,
            "No data rows should be present when no records are found.");

        getTest().pass("'No Records Found' message verified for non-existent user '" +
            nonExistentUser + "'.");
        log.info("TEST 09 PASSED. 'No Records Found' confirmed.");
    }

    // =========================================================================
    // TEST 10: Verify Results Table Structure
    // =========================================================================

    @Test(
        priority = 10,
        description = "Verify that the results table is visible, has the expected " +
                      "column headers, and that all rows are readable with non-empty data."
    )
    public void test10_verifyResultsTable() {
        log.info("=== TEST 10: Verify Results Table Structure ===");

        UserSearchPage searchPage = loginAndGoToUserSearch();
        UserResultPage resultPage = searchPage.getResultPage();

        getTest().info("Step 1: Verifying results table is visible.");
        Assert.assertTrue(resultPage.isResultsTableDisplayed(),
            "Results table should be displayed on the System Users page.");

        getTest().info("Step 2: Reading and verifying table column headers.");
        List<String> headers = resultPage.getTableHeaders();
        getTest().info("Headers found: " + headers);

        Assert.assertTrue(headers.contains("Username"),
            "Table should have a 'Username' column. Found: " + headers);
        Assert.assertTrue(headers.contains("User Role"),
            "Table should have a 'User Role' column. Found: " + headers);
        Assert.assertTrue(headers.contains("Employee Name"),
            "Table should have an 'Employee Name' column. Found: " + headers);
        Assert.assertTrue(headers.contains("Status"),
            "Table should have a 'Status' column. Found: " + headers);

        getTest().info("Step 3: Reading all rows and verifying data.");
        List<UserResultPage.UserRow> rows = resultPage.getAllRows();
        int rowCount = rows.size();
        getTest().info("Total rows read from table: " + rowCount);

        Assert.assertTrue(rowCount > 0,
            "Results table should contain at least one user record by default.");

        for (UserResultPage.UserRow row : rows) {
            Assert.assertFalse(row.username().isEmpty(),
                "Every result row should have a non-empty username. Offending row: " + row);
            Assert.assertFalse(row.userRole().isEmpty(),
                "Every result row should have a non-empty User Role. Offending row: " + row);
            Assert.assertFalse(row.status().isEmpty(),
                "Every result row should have a non-empty Status. Offending row: " + row);
        }

        List<String> usernames = resultPage.getAllUsernames();
        getTest().info("Usernames in results: " + usernames);

        getTest().pass("Table structure verified: " + headers.size() + " headers, " +
            rowCount + " readable rows with valid data.");
        log.info("TEST 10 PASSED. {} headers, {} rows.", headers.size(), rowCount);
    }
}
