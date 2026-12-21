# cucumber-java-framework

[![Tests](https://github.com/niranjankagri/cucumber-java-framework/actions/workflows/tests.yml/badge.svg)](https://github.com/niranjankagri/cucumber-java-framework/actions/workflows/tests.yml)

A BDD UI test automation framework built with **Java 17**, **Cucumber**, **Selenium WebDriver** and the **JUnit Platform** (JUnit 6).

It tests the public [OrangeHRM demo](https://opensource-demo.orangehrmlive.com) application: logging in and out, rejecting bad credentials, and searching system users on the Admin page. Scenarios are written in plain-English Gherkin, and every run produces a single self-contained HTML report.

## Tech stack

| Tool | Purpose |
|------|---------|
| Java 17 | Language |
| Maven | Build and dependency management |
| Cucumber 8 | Gherkin feature files, step definitions and hooks |
| Selenium WebDriver 4 | Browser automation (Selenium Manager downloads the driver) |
| JUnit Platform 6 | Runs the features (`@Suite` + Cucumber engine) and provides the assertions (Jupiter) |
| PicoContainer | Shares one `TestContext` between hooks and steps per scenario |
| GitHub Actions | Runs every scenario in headless Chrome on each push |

## Project structure

```
cucumber-java-framework
├── .github/workflows/tests.yml       GitHub Actions: all scenarios, headless Chrome
├── docs/images                       Screenshots used in this README
├── pom.xml                           Maven dependencies and plugins
└── src
    ├── main/java/com/automation/ui
    │   ├── config
    │   │   └── Config                Settings from config.properties (overridable with -D)
    │   ├── driver
    │   │   └── DriverFactory         One browser per thread: chrome, firefox or edge, optional headless
    │   ├── pages                     Page objects
    │   │   ├── BasePage              Click / type / read helpers with explicit waits
    │   │   ├── AppPage               Layout shared after login: side menu, page title, logout
    │   │   ├── LoginPage
    │   │   ├── DashboardPage
    │   │   └── SystemUsersPage       Admin → User Management: filters and result table
    │   └── report
    │       └── HtmlReportPlugin      Generates the custom HTML test report
    ├── test/java/com/automation/ui
    │   ├── config
    │   │   └── ConfigTest            Unit tests of the setting checks (no browser)
    │   ├── context
    │   │   └── TestContext           Per-scenario state: config and page objects
    │   ├── hooks
    │   │   └── Hooks                 Starts/stops the browser, screenshot on failure
    │   ├── runners
    │   │   └── TestRunner            JUnit Platform suite: features, glue, report plugins
    │   └── steps
    │       ├── LoginSteps
    │       └── AdminSteps
    └── test/resources
        ├── config.properties         Base URL, browser, headless, timeout, credentials
        └── features
            ├── login.feature
            └── admin.feature
```

## Test cases

Every scenario carries its test case ID in its name and as a tag (`[TC-101] Successful login with valid credentials`, `@TC-101`). The seven cases (login TC-101 to TC-104, admin TC-105 to TC-107) are written out for a manual run in [docs/manual-test-cases.md](docs/manual-test-cases.md); run one with `mvn test -Dcucumber.filter.tags="@TC-106"`.

## How it works

The framework has three layers:

1. **Feature files** (`features/*.feature`) describe behaviour in Gherkin and contain no code.
2. **Step definitions** (`steps`) turn each Gherkin line into calls on page objects and JUnit assertions. They contain no locators.
3. **Page objects** (`pages`) hold the locators and the actions of one page. `BasePage` waits for every element explicitly, so there are no `Thread.sleep` calls or implicit waits.

`Hooks` opens a fresh browser before each scenario and closes it afterwards. PicoContainer creates one `TestContext` per scenario and passes it to the hooks and every step class through their constructors, so nothing is shared through static fields.

### Scenarios

**Login** (`login.feature`)

| Scenario | Checks |
|----------|--------|
| Successful login with valid credentials | Dashboard URL and title |
| Login is rejected when the password is wrong / the user is unknown | "Invalid credentials" banner (Scenario Outline) |
| Login is not submitted without a password | "Required" under the Password field |
| Successful logout | Back on the login page |

**Admin user management** (`admin.feature`)

| Scenario | Checks |
|----------|--------|
| Open the System Users page from the menu | URL and page title |
| Search users by username and status | Every result row has the searched username and status |
| Reset clears the search filters | Username and Status filters are empty again |

Scenarios are tagged `@login`, `@admin` and `@smoke`.

## Prerequisites

- JDK 17 or newer
- Maven 3.6 or newer
- Chrome (default), Firefox or Edge installed
- Internet access (the tests use the live OrangeHRM demo site)

No driver binary is needed: Selenium Manager downloads the matching driver on the first run.

## Running the tests

From the project root:

```bash
mvn clean test
```

`mvn test` also runs `ConfigTest`, a few unit tests that need no browser. Run only them with `mvn test -Dtest=ConfigTest`.

Common options (any value in `config.properties` can be overridden with `-D`):

```bash
mvn clean test -Dheadless=true                     # no browser window
mvn clean test -Dbrowser=firefox                   # chrome | firefox | edge
mvn clean test -Dcucumber.filter.tags="@smoke"     # run a subset by tag
mvn clean test -Dcucumber.filter.tags="@login and not @smoke"
```

To run from an IDE, right-click `TestRunner` (or a `.feature` file with the Cucumber plugin) and choose **Run**.

Results are written to `target/`:

- `cucumber-reports/ui-test-report.html`: the custom HTML report (see below)
- `cucumber-reports/cucumber.html`, `cucumber.json`, `cucumber.xml`: Cucumber's standard reports
- `screenshots/`: a PNG of the browser for every failed scenario
- `surefire-reports/`: Surefire results (one test per scenario)

## HTML report

`HtmlReportPlugin` (registered in `TestRunner`) writes a single self-contained HTML file after each run. Open it in any browser; it needs no other files, so it can be shared or archived on its own.

It shows:

- a header with the start time, duration, number of features and steps, and an overall verdict
- a pass-rate ring, scenario counts with a stacked result bar, and the browser, Java version and OS
- scenarios grouped by feature, each with its tags, location, and a duration bar scaled to the slowest scenario
- every Gherkin step with a pass/fail/skip mark, highlighted parameters and its duration
- messages written with `scenario.log(...)` and images attached with `scenario.attach(...)`, including the screenshot taken when a scenario fails
- the error message and a collapsible stack trace for failed scenarios (failed scenarios open automatically)
- a search box (scenario name, feature or `@tag`), status filters, expand/collapse all and a light/dark theme toggle

![HTML test report](docs/images/html-report.png)

## Continuous integration

`.github/workflows/tests.yml` runs every scenario with `mvn clean test -Dheadless=true` in Chrome on every push and pull request (JDK 17, Maven cache). The custom HTML report, Cucumber's reports and the screenshots of failed scenarios are kept as the run's **cucumber-reports** artifact, and the badge at the top shows the latest result. [Automation Coverage & Quality Intelligence](https://github.com/niranjankagri/automation-coverage-quality-intelligence) reads `cucumber.xml` from that artifact for its cross-repository dashboard.

CI also runs every Tuesday at 23:15 UTC without a code change, so a broken dependency or a change outside the repository shows up within a week. Dependabot proposes dependency and GitHub Actions updates once a month (minor and patch updates grouped, major versions as separate pull requests).

`main` is protected by a ruleset: every change goes through a pull request, and this CI job must pass before it is merged.

## Configuration

| What | Where |
|------|-------|
| Base URL, browser, headless, wait timeout, credentials | `src/test/resources/config.properties`, or `-D<key>=...` |
| Which features, glue and report plugins run | `@SelectClasspathResource` and `@ConfigurationParameter` in `TestRunner` |
| Locators | the page object classes under `pages` |

Settings are checked before the browser starts: `headless` must be `true` or `false` and `timeoutSeconds` a whole number above 0. A typo such as `-Dheadless=yes` stops the run with `Setting 'headless' must be true or false, but is 'yes'` instead of quietly opening a browser window.

## Adding a new test

1. Write the scenario in a `.feature` file under `src/test/resources/features`.
2. If it uses a new page, add a page object under `pages` that extends `AppPage` (or `BasePage` for pages shown before login).
3. Add a getter for the new page in `TestContext`.
4. Add the step definitions to a class under `steps` that takes `TestContext` in its constructor.
5. Run `mvn clean test`. Cucumber prints a snippet for any step that has no definition yet.

## License

[MIT](LICENSE)
