# QA Playground — Playwright Java tests

End-to-end test framework for [QA Playground](https://github.com/mikhai-prykhodko/qa-playground), a
multi-market shop (Switzerland, Germany, Austria, UK; German, French, Italian, English) with
deliberately tricky UI.

The Java counterpart of [qa-playground-playwright-ts](https://github.com/mikhai-prykhodko/qa-playground-playwright-ts):
same app, same test ids, same bug numbers, different stack.

| | |
|---|---|
| Browser automation | Playwright Java 1.65 |
| Test runner | JUnit 6 (Jupiter) |
| Language / build | Java 21, Maven (wrapper included) |
| Assertions | Playwright web-first assertions (`assertThat(locator)`), AssertJ |
| Report | Allure (steps, screenshots and Playwright traces of failures) |
| App under test | Testcontainers starts the app's Docker image, or any URL |
| Code quality | Spotless (palantir-java-format), Checkstyle, Error Prone |

> **Status:** all 5 phases of the [plan](#roadmap) done: every TS test is ported (same ids), CI runs the
> market × browser matrix and publishes one Allure report.

## Quick start

Needs **JDK 21+** and Docker (only for testing against the Docker image). On macOS, `make` picks
JDK 21 by itself even if your default `java` is older; with plain Maven set `JAVA_HOME`. An older JDK
gets a clear message from the Maven Enforcer plugin.

```bash
cp .env.example .env
make install
make t ID=AUTH-01
```

`make install` also installs the browsers (`BROWSERS="chromium"` for just one).

## Running

```bash
make t ID=AUTH-01                          # one test by id
make t ID="AUTH-01 | AUTH-03" HEADED=true  # several, with the browser visible
make smoke MARKET=uk BROWSER=webkit        # a market and a browser
make test APP=image                        # against the release pinned in pom.xml (Docker)
make test APP=local                        # against a local app build (qa-playground:local)
make known-issues                          # bug report run: known bugs fail for real
make report                                # build and open the Allure report
make check                                 # Checkstyle, Error Prone compile, formatting (as in CI)
```

The same with Maven: `./mvnw test -Dgroups=AUTH-01 -Dmarket=uk -Dbrowser=webkit`.

| Variable (make / `-D` / env) | Meaning |
|---|---|
| `ID` / `-Dgroups` | test ids or tags, as a JUnit tag expression (`smoke & !AUTH-03`) |
| `MARKET` / `-Dmarket` / `MARKET` | `ch` (default), `de`, `at`, `uk` |
| `UI_LANG` / `-Dlang` / `UI_LANG` | a language of the market; default: its first. Not `LANG`, which is the OS locale |
| `BROWSER` / `-Dbrowser` / `BROWSER` | `chromium` (default), `firefox`, `webkit` |
| `APP` / `-Dbase.url` / `BASE_URL` | where the app runs (see below) |
| `HEADED` / `-Dheaded` / `HEADED` | `true` shows the browser |

Settings are read from: JVM system property → environment variable → `.env` → default. An explicitly
empty value (`-Dbase.url=`) wins without falling back to `.env`.

### App under test

- `BASE_URL` set (the default `.env` points at GitHub Pages) → that URL is used, nothing is started.
- `BASE_URL` empty → **Testcontainers** starts the Docker image pinned in `pom.xml` (`app.image`), or
  `APP_IMAGE`, waits for `/healthz`, and removes the container when the run ends. The run prints the app
  version from `/version.json`.

## Structure

```
src/main/java/…/qaplayground/
├── config/       Config (system property → env → .env), AppUnderTest (URL or Testcontainers)
├── data/         Market rules, languages, expected UI texts, test users (records and enums)
│                 KnownIssues: the register of real bugs
├── components/   Header, MiniCart, CartLine, ProductCard, OptionGroup, FilterPanel, SearchBox, Footer, …
├── pages/        Home, Login, Shop, Product, Cart, Checkout, Forms, Dynamic, Tables, Frames, Dialogs, Legacy
├── flows/        ShoppingFlow, CheckoutFlow: business steps across pages
├── junit/        @UiTest, PlaywrightExtension, KnownIssueExtension, ReferenceMarketCondition,
│                 @LoggedInAs, @WithoutCookieConsent
├── a11y/         WcagCheck: 11 page-wide WCAG checks that axe-core doesn't do
└── util/         Money, UiTexts (UI text collector for i18n), DataLayer (analytics events)
src/test/java/…/qaplayground/
├── features/     page and component tests: auth, cart, checkout, shop, product, search, navigation,
│                 playground (forms, dialogs, dynamic, frames, tables), legacy, locators
├── e2e/          journeys across pages: purchases, checkout access, cart persistence, market switching …
├── crosscutting/ qualities across the site: accessibility, i18n, analytics (dataLayer), network mocking
└── meta/         TestIdRulesTest: the test-id rules
config/checkstyle.xml   lint rules
Makefile                shortcuts
```

## Framework design

### Fixtures → a JUnit extension

`@UiTest` registers `PlaywrightExtension`, the equivalent of the TS fixtures. Tests declare what they
need as parameters:

```java
@UiTest
class LoginTest {
    @Test
    @Tag("AUTH-01")
    void standardUserCanLogInAndOut(LoginPage loginPage, Page page, MarketContext ctx) { … }
}
```

- **Per thread**: one Playwright and one Browser (Playwright Java is not thread-safe).
- **Per test**: a fresh BrowserContext and Page with the app's base URL, cookie consent and (with
  `@LoggedInAs(User.STANDARD)`) the login session put into browser storage before the app loads.
- **Resolvable parameters**: any page object or flow, `Page`, `BrowserContext`, `Browser`,
  `MarketContext`. One instance per test, shared by `@BeforeEach` and the test method.
- **On failure**: a full-page screenshot and the Playwright trace go into the Allure report
  (`npx playwright show-trace target/traces/<test>.zip`).

Why not Playwright's own `@UsePlaywright`? It injects `Page` and `Browser`, but not page objects or the
market context, and it can't seed storage per test.

### Page objects

Same conventions as the TS repo: elements are `public final Locator` fields, methods only for elements
with parameters and for actions, no getters, texts from the market context so one page object works in
every language. One difference: Java needs a one-line constructor in every subclass
(`super(page, ctx)`).

### Steps in the report

- `@Step("Switch market to {market}")` on page-object actions (Allure + AspectJ): the step shows the
  arguments.
- Actions with secrets use `Allure.step("Log in as " + username, () -> …)` instead: `@Step` records
  every argument in the result files, and Allure's "masked" parameters are only hidden in the UI.
  The password never reaches the report or CI artifacts.
- `step("log out: the login link is back", () -> { … })` for the phases of a test, named after the
  expected outcome.

### Flows

The layer above page objects: business steps composed from several pages
(`shopping.addCheapestProductBelow(threshold)`, `checkout.placeOrder()`), injected like page objects.
They discover the live catalog first; when it has nothing suitable, the test is **skipped with the
reason** (a data gap, not a failure).

### Markets: which tests run where

Tests tagged `market` depend on the market and run in every one (`MARKET=uk`). All others (checkout
redirects, session handling, …) run in the reference market `ch-de` only and are skipped elsewhere,
with the reason. Same rule as the `@market` tag in the TS repo.

### Test ids

Every test has a unique id tag, like a test case key: `@Tag("AUTH-01")`, the same ids as the TS repo.
Parameterized tests have one id for all their rows (`AUTH-02` covers every invalid-credentials case).

`make test-ids` (part of `make check`) lists every test without running it and fails when a test has no
id or several, when two tests share one, or when the known-issues register points at an id that does
not exist. Ids are stable: never renumber or reuse them.

### Known issues: real bugs, a green build, and a bug report

The app has real bugs. The tests don't know about them: they check correct behaviour and fail. The
register `KnownIssues` links bug tickets to the affected test ids, scoped to where the bug shows:

```java
issue("QA-1", "Austria: the cart charges 19% VAT instead of 20%", "CART-01").onlyIn("at-de"),
issue("QA-18", "…66px too wide at 320px…", "WCAG-11-forms").onlyOn("linux"),
```

JUnit has no "expected failure" status like Playwright's `test.fail()`, so `KnownIssueExtension` maps
it like this:

| Run | A known bug's test | Build |
|---|---|---|
| `make test` | fails → reported as **skipped** with "Known issue QA-1: … — <assertion message>"; screenshot and trace in Allure | green |
| `make known-issues` | fails for real | red, by design |
| bug fixed | passes → **fails** with "Expected to fail because of known issue QA-1, but it passed: remove QA-1" | red |

A new bug (not in the register) still fails the build. Entries are added as their tests are ported;
`make test-ids` makes sure they point at real tests.

## Accessibility

Every page of the site (`SitePages`, plus a product page found by discovery) goes through the same
generic checks; the tests don't know which pages have problems.

- **`AccessibilityTest`** (A11Y-01 per page, A11Y-02 product page): an axe-core scan with the official
  Java binding (`com.deque.html.axe-core:playwright`), WCAG 2.0–2.2 A/AA. Serious and critical violations
  fail; all violations are attached as `axe-violations.json`; what axe can't decide ("incomplete") is
  listed as "needs manual review".
- **`WcagChecksTest`** (WCAG-01 … WCAG-11): one test per check, one row per page.

| Id | Check | WCAG |
|---|---|---|
| WCAG-01 | fields have a visible label, not just a placeholder | 3.3.2 |
| WCAG-02 | personal-data fields declare autocomplete | 1.3.5 |
| WCAG-03 | fields marked * are required for assistive tech too | 3.3.2 |
| WCAG-04 | alt texts describe, decorative images are hidden | 1.1.1 |
| WCAG-05 | everything clickable is keyboard-focusable | 2.1.1 |
| WCAG-06 | heading levels are not skipped | 1.3.1 |
| WCAG-07 | link texts say where they go | 2.4.4 |
| WCAG-08 | links opening a new tab say so | 3.2.5 |
| WCAG-09 | auto-updating content can be paused (still changing after 5 s) | 2.2.2 |
| WCAG-10 | animations stop when reduced motion is preferred | 2.3.3 |
| WCAG-11 | no horizontal scrolling at 320px width (names the element that sticks out) | 1.4.10 |

The Java axe binding scans **into nested iframes**, and found a contrast bug the TS suite misses: the
button in the nested frame on /frames (3.76:1, needs 4.5:1), registered as **QA-19**.

## CI (GitHub Actions)

`.github/workflows/ci.yml` runs on every push and pull request, nightly, and by hand (with an optional
app image, e.g. `:edge`):

| Job | What |
|---|---|
| Checks (JDK 21) | formatting, Checkstyle, Error Prone compile, test-id rules — no browser needed; the tests start only when these pass |
| Checks (JDK 25, compatibility) | the same on the newest LTS, reported separately; does not block the tests |
| Tests (8 jobs) | `ch-de`, `ch-fr`, `ch-it`, `de-de`, `at-de`, `uk-en` in Chromium, plus `ch-de` in Firefox and WebKit. Each installs its browser with its Linux libraries and starts the pinned app image with **Testcontainers**; one rerun for a failing test |
| Allure report | merges the results of all jobs into one report. Every result carries `market` and `browser` as parameters, so the same test in two markets stays two results |
| Publish | the report goes to GitHub Pages (only from `main`) |

`.github/workflows/known-issues.yml` (Mondays, or by hand) runs the same suite with `-Dknown.issues=report`:
known bugs fail for real, and the bug report is kept as an artifact. Each job ends with a **summary by bug
id** (`scripts/known_issues_summary.py`, in the job summary): which known bugs still fail and where, which
pass again ("fixed? remove them"), and every failure that is **not** a known bug. A job is green while
only known bugs fail, and red on a new failure or when no results were written, so "red" always means
something new.

## Java vs TypeScript: what was different

Porting the TS suite surfaced a handful of Java-specific pitfalls; each is handled in the framework:

| Topic | In Java | Where |
|---|---|---|
| Regex in assertions | Playwright runs a Java `Pattern` in the **browser's JavaScript** regex engine: `Pattern.quote()` (`\Q…\E`) silently never matches | Checkstyle rule forbids `Pattern.quote` |
| Expected money format | Java's `NumberFormat` and the browser's `Intl` disagree for some locales (fr-CH) | `BasePage.money()` formats with the browser's `Intl` |
| `expect.poll()` | does not exist in Playwright Java | `page.waitForCondition(() -> …)` |
| Route handlers | run on the test thread while a Playwright call waits, so they must never block | API-03 keeps the request pending and answers it later |
| `List.of(…).contains(null)` | throws instead of returning `false` (dataLayer entries without an event name) | null-filter before `contains` |
| "Expected failure" | JUnit has none | known issues are reported as skipped, see above |
| Stack traces | the JVM drops them for exceptions thrown often ("fast throw") | `-XX:-OmitStackTraceInFastThrow` in the test JVM |
| One id per parameterized test | JUnit tags are per method, not per row | `I18N-15` covers every page; a known issue can target one row: `onlyFor("/cart")` |

## Code quality

| Command | Tool | What it checks |
|---|---|---|
| `make format` / `spotless:check` | Spotless + palantir-java-format | formatting, import order, unused imports |
| `make lint` | Checkstyle (`config/checkstyle.xml`) | naming, imports, braces, **no `Thread.sleep`/`waitForTimeout`**, **`setForce(true)` only with a reason**, no JUnit `Assertions` (use web-first assertions) |
| `make compile` | Error Prone | bug patterns the compiler lets through; **any warning fails the build** (like ESLint's `--max-warnings=0`) |

## Roadmap

1. ✅ **Foundation**: Maven, Java 21, config, market data, Testcontainers, base classes, extension, login tests
2. ✅ Page objects and flows, test-id uniqueness check, known-issues register (JUnit extension)
3. ✅ Port the TS tests (features, journeys, i18n, analytics, network mocking)
4. ✅ Accessibility: axe-core + custom WCAG checks
5. ✅ CI: market × browser matrix, Allure report on GitHub Pages, known-issues workflow
