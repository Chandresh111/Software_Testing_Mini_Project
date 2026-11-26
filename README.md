# OrangeHRM Admin User Search – Selenium Automation Mini Project

> **B.Tech Software Testing Mini Project** | Java · Selenium 4 · TestNG · Page Object Model

---

## Project Overview

This project automates the **Admin → User Management → Users (User Search)** module of the live OrangeHRM demo application using the Selenium WebDriver 4.x framework in Java.

It is structured as a professional, production-grade automation framework following:
- **Page Object Model (POM)** pattern
- **TestNG** test runner
- **ExtentReports** for rich HTML test reports
- **Log4j2** for structured logging
- **WebDriverManager** for automatic browser driver management

---

## Objective

| Goal | Detail |
|------|--------|
| Application Under Test | [OrangeHRM Demo](https://opensource-demo.orangehrmlive.com/web/index.php/auth/login) |
| Module | Admin → User Management → Users |
| Test Type | Functional, UI Automation (Read-only search tests) |
| Total Test Cases | **10 automated test scenarios** |

---

## Technologies Used

| Tool / Library | Version | Purpose |
|---|---|---|
| Java | 17 (source/target) | Programming language |
| Selenium WebDriver | 4.27.0 | Browser automation |
| TestNG | 7.10.2 | Test runner and assertions |
| WebDriverManager | 5.9.2 | Auto-manages chromedriver/geckodriver |
| ExtentReports | 5.1.2 | HTML test execution report |
| Log4j2 | 2.24.3 | Structured logging (console + file) |
| Apache Commons IO | 2.18.0 | Screenshot file handling |
| Maven | 3.10+ | Build and dependency management |
| Chrome | Latest | Default test browser |

---

## Project Structure

```
Mini_project_ST/
├── pom.xml                                        # Maven build file
├── testng.xml                                     # TestNG suite configuration
├── README.md                                      # This file
│
├── src/
│   ├── main/
│   │   ├── java/com/itm/selenium/
│   │   │   ├── base/
│   │   │   │   └── BaseTest.java                  # Setup/teardown, ExtentReports, screenshots
│   │   │   ├── pages/
│   │   │   │   ├── LoginPage.java                 # Login page interactions
│   │   │   │   ├── UserSearchPage.java            # Admin → Users page navigation & verification
│   │   │   │   ├── UserFilterPage.java            # Filter panel: username, role, employee, status
│   │   │   │   └── UserResultPage.java            # Results table reading & verification
│   │   │   └── utils/
│   │   │       ├── ConfigReader.java              # Reads config.properties
│   │   │       ├── DriverFactory.java             # Creates/destroys WebDriver instances
│   │   │       └── WaitUtil.java                  # Centralised explicit-wait helpers
│   │   └── resources/
│   │       ├── config.properties                  # All configurable settings & test data
│   │       └── log4j2.xml                         # Log4j2 configuration
│   │
│   └── test/
│       └── java/com/itm/selenium/
│           └── UserSearchTest.java                # 10 TestNG test cases
│
└── test-output/
    ├── ExtentReport.html                          # HTML test report (generated after run)
    ├── screenshots/                               # Failure screenshots (auto-captured)
    └── logs/
        └── automation.log                         # Full execution log
```

---

## Setup Instructions

### Prerequisites

| Requirement | Minimum Version |
|---|---|
| Java JDK | 17+ |
| Apache Maven | 3.8+ |
| Google Chrome | Latest stable |
| Internet access | Required (live OrangeHRM demo) |

> **Note:** You do **not** need to download ChromeDriver manually.  
> WebDriverManager downloads the correct driver automatically at runtime.

### Installation

```bash
# 1. Clone or unzip the project
cd "Mini_project_ST"

# 2. Verify Java and Maven
java -version    # Should show 17+
mvn -version     # Should show 3.8+

# 3. Download all Maven dependencies (one-time)
mvn dependency:resolve
```

---

## Configuration

All settings live in [`src/main/resources/config.properties`](src/main/resources/config.properties).  
**Never** hard-code credentials or URLs in test classes.

```properties
# Application URL
base.url=https://opensource-demo.orangehrmlive.com/web/index.php/auth/login

# Login credentials
username=Admin
password=admin123

# Browser selection  (chrome | firefox | edge)
browser=chrome

# Timeouts (seconds)
explicit.wait=20

# Test data
test.existing.username=Admin
test.nonexistent.username=xyzUserNotExist999
test.user.role=Admin
test.employee.name=Admin
test.status=Enabled
```

---

## How to Execute Tests

### Run all 10 tests (default Chrome)
```bash
mvn clean test
```

### Run with a different browser
```bash
mvn clean test -Dbrowser=firefox
mvn clean test -Dbrowser=edge
```

### Run a single test method
```bash
mvn clean test -Dtest="UserSearchTest#test03_searchByUsername"
```

### Run with verbose TestNG output
```bash
mvn clean test -e
```

---

## Test Scenarios

| # | Test Method | Description |
|---|---|---|
| 1 | `test01_verifyAdminLogin` | Log in with valid credentials → verify Dashboard appears |
| 2 | `test02_verifyUserSearchPage` | Navigate Admin → Users → verify heading "System Users" and table |
| 3 | `test03_searchByUsername` | Filter by known username → verify result contains that username |
| 4 | `test04_searchByUserRole` | Filter by User Role (Admin) → verify all rows have that role |
| 5 | `test05_searchByEmployeeName` | Autocomplete employee name → select suggestion → verify results |
| 6 | `test06_searchByStatus` | Filter by Status (Enabled) → verify all rows show Enabled |
| 7 | `test07_combinedFiltersSearch` | Apply Username + Role filters together → verify combined results |
| 8 | `test08_resetFilters` | Enter filter, click Reset → verify fields are cleared |
| 9 | `test09_searchNonExistingUser` | Search for non-existent username → verify "No Records Found" |
| 10 | `test10_verifyResultsTable` | Verify table visibility, column headers, row count, data integrity |

> **Important:** All tests are **read-only**. No users are created, modified, or deleted.

---

## Report Location

After `mvn clean test`, the HTML report is generated at:

```
test-output/ExtentReport.html
```

Open this file in any browser to view:
- Overall pass/fail statistics
- Individual test step logs
- Failure screenshots embedded in the report
- System information (browser, Java version, URL)

---

## Screenshot Location

Failure screenshots are automatically captured and saved to:

```
test-output/screenshots/<TestName>_<timestamp>.png
```

Screenshots are also embedded directly in the ExtentReport HTML.

---

## Log Location

The full execution log is written to:

```
test-output/logs/automation.log
```

Console output mirrors the log file at INFO level.

---

## Framework Architecture

```mermaid
flowchart TD
    A["testng.xml\n(Suite Config)"] --> B["UserSearchTest\n(Test Class)"]
    B --> C["BaseTest\n(Setup · Teardown · Reports · Screenshots)"]
    C --> D["DriverFactory\n(WebDriver lifecycle)"]
    C --> E["ConfigReader\n(config.properties)"]
    B --> F["LoginPage"]
    B --> G["UserSearchPage"]
    B --> H["UserFilterPage"]
    B --> I["UserResultPage"]
    F & G & H & I --> J["WaitUtil\n(Explicit Waits)"]
    C --> K["ExtentReports\n(HTML Report)"]
```

---

## Page Object Design

| Page Class | Responsibility |
|---|---|
| `LoginPage` | Username/password input, login button, dashboard verification |
| `UserSearchPage` | Menu navigation, page-heading verification, POM factory methods |
| `UserFilterPage` | All four filter fields, Search button, Reset button, autocomplete |
| `UserResultPage` | Table reading, header verification, row extraction, no-records check |

---

## Key Design Decisions

- **No `Thread.sleep()`** – all waits use `WebDriverWait` + `ExpectedConditions`.
- **ThreadLocal WebDriver** – supports parallel test execution without shared-state issues.
- **Vue.js custom dropdowns** – handled by clicking the trigger div, waiting for the option list, then clicking the matching span (native `<select>` interactions do not work here).
- **Employee Name autocomplete** – waits for the `oxd-autocomplete-dropdown` to appear before clicking the first suggestion.
- **No hard-coded demo data** – test data is configurable via `config.properties`.
- **Record class `UserRow`** – immutable value object for clean row data access.

---

## Author

**Mini Project – Software Testing (B.Tech)**  
Module: Admin User Search Automation  
Framework: Selenium WebDriver 4 + TestNG + POM  
