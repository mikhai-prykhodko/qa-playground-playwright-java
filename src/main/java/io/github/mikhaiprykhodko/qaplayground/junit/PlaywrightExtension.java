package io.github.mikhaiprykhodko.qaplayground.junit;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import io.github.mikhaiprykhodko.qaplayground.components.CookieBanner;
import io.github.mikhaiprykhodko.qaplayground.config.AppUnderTest;
import io.github.mikhaiprykhodko.qaplayground.config.Config;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.BaseFlow;
import io.github.mikhaiprykhodko.qaplayground.pages.BasePage;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

/**
 * Browser lifecycle and dependency injection for UI tests (the "fixtures" of this framework).
 *
 * <ul>
 *   <li><b>Per thread</b>: one Playwright and one Browser. Playwright Java is not thread-safe, so
 *       objects never cross threads; this keeps parallel runs safe.
 *   <li><b>Per test</b>: a fresh BrowserContext and Page (full isolation: storage, cookies), with the
 *       base URL of the app under test, storage seeded before the app loads, and tracing on.
 *   <li><b>On failure</b>: a screenshot and the Playwright trace are attached to the Allure report
 *       (open the trace with {@code npx playwright show-trace}).
 * </ul>
 *
 * <p>Why not Playwright's own {@code @UsePlaywright}? It injects Page and Browser, but not page
 * objects or the market context, and cannot seed storage per test.
 */
public final class PlaywrightExtension implements BeforeEachCallback, AfterEachCallback, ParameterResolver {

    private static final Namespace NAMESPACE = Namespace.create(PlaywrightExtension.class);
    private static final ThreadLocal<@Nullable Browser> BROWSER = new ThreadLocal<>();
    // absolute: Playwright writes the file from its driver process, which has its own working folder
    private static final Path TRACES = Paths.get("target", "traces").toAbsolutePath();

    @Override
    // the browser lives for the whole run (closed with Playwright by the root store), the context
    // until afterEach(), which closes it: neither belongs in try-with-resources
    @SuppressWarnings("resource")
    public void beforeEach(ExtensionContext context) {
        BrowserContext browserContext =
                browser(context).newContext(new Browser.NewContextOptions().setBaseURL(AppUnderTest.baseUrl()));

        browserContext
                .tracing()
                .start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
        seedStorage(browserContext, context);

        ExtensionContext.Store store = context.getStore(NAMESPACE);

        store.put(BrowserContext.class, browserContext);
        store.put(Page.class, browserContext.newPage());
        MarketContext marketContext = MarketContext.of(Config.market(), Config.lang());

        store.put(MarketContext.class, marketContext);
        // part of each result's identity: in the merged CI report, CART-01 in ch-de and in uk-en (or in
        // Chromium and WebKit) are different results, not retries of one test
        Allure.parameter("market", marketContext.toString());
        Allure.parameter("browser", Config.browser());
    }

    @Override
    public void afterEach(ExtensionContext context) throws IOException {
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        BrowserContext browserContext = store.remove(BrowserContext.class, BrowserContext.class);

        if (browserContext == null) {
            return;
        }

        if (context.getExecutionException().isPresent()) {
            attachEvidence(context, store.get(Page.class, Page.class), browserContext);
        } else {
            browserContext.tracing().stop();
        }

        browserContext.close();
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        Class<?> type = parameter.getParameter().getType();

        return type == Page.class
                || type == BrowserContext.class
                || type == Browser.class
                || type == MarketContext.class
                || BasePage.class.isAssignableFrom(type)
                || BaseFlow.class.isAssignableFrom(type);
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        Class<?> type = parameter.getParameter().getType();
        ExtensionContext.Store store = context.getStore(NAMESPACE);

        if (type == Browser.class) {
            return browser(context);
        }

        if (BasePage.class.isAssignableFrom(type) || BaseFlow.class.isAssignableFrom(type)) {
            // one instance per class and test, shared by @BeforeEach and the test method
            return store.computeIfAbsent(type, t -> newPageObject(type, store));
        }

        return requireNonNull(store.get(type, type), type.getSimpleName() + " was not created in beforeEach");
    }

    /** The browser of the current thread, launched on first use and closed when the run ends. */
    private static Browser browser(ExtensionContext context) {
        Browser browser = BROWSER.get();

        if (browser == null || !browser.isConnected()) {
            Playwright playwright = Playwright.create();

            browser = browserType(playwright).launch(new BrowserType.LaunchOptions().setHeadless(Config.headless()));
            BROWSER.set(browser);
            // the root store closes AutoCloseable values after the last test
            context.getRoot()
                    .getStore(NAMESPACE)
                    .put("playwright-" + Thread.currentThread().threadId(), playwright);
        }

        return browser;
    }

    private static BrowserType browserType(Playwright playwright) {
        return switch (Config.browser()) {
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            case "chromium" -> playwright.chromium();
            default -> throw new IllegalArgumentException("Unknown BROWSER '" + Config.browser() + "'");
        };
    }

    /** Puts cookie consent and the login session into the browser storage before any app code runs. */
    private static void seedStorage(BrowserContext browserContext, ExtensionContext context) {
        if (annotation(context, WithoutCookieConsent.class).isEmpty()) {
            browserContext.addInitScript("window.localStorage.setItem(" + json(CookieBanner.STORAGE_KEY) + ", 'all');");
        }

        annotation(context, LoggedInAs.class)
                .map(LoggedInAs::value)
                .ifPresent(user -> browserContext.addInitScript(
                        "window.sessionStorage.setItem('qa.session', " + json(session(user)) + ");"));
    }

    private static String session(User user) {
        return "{\"username\":" + json(user.username()) + ",\"displayName\":" + json(user.displayName()) + ",\"role\":"
                + json(user.role()) + "}";
    }

    /** A JSON/JS string literal. */
    private static String json(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /** The annotation on the test method, else on its class (or an enclosing class). */
    private static <A extends java.lang.annotation.Annotation> Optional<A> annotation(
            ExtensionContext context, Class<A> type) {
        Optional<A> onMethod = AnnotationSupport.findAnnotation(context.getTestMethod(), type);

        if (onMethod.isPresent()) {
            return onMethod;
        }

        for (Optional<ExtensionContext> c = Optional.of(context);
                c.isPresent();
                c = c.get().getParent()) {
            Optional<A> onClass = AnnotationSupport.findAnnotation(c.get().getTestClass(), type);

            if (onClass.isPresent()) {
                return onClass;
            }
        }

        return Optional.empty();
    }

    private static Object newPageObject(Class<?> type, ExtensionContext.Store store) {
        try {
            return type.getConstructor(Page.class, MarketContext.class)
                    .newInstance(
                            requireNonNull(store.get(Page.class, Page.class)),
                            requireNonNull(store.get(MarketContext.class, MarketContext.class)));
        } catch (NoSuchMethodException
                | InstantiationException
                | IllegalAccessException
                | InvocationTargetException e) {
            throw new ParameterResolutionException(
                    type.getSimpleName() + " needs a public constructor (Page, MarketContext)", e);
        }
    }

    /** Screenshot and trace of a failed test, attached to the Allure report. */
    private static void attachEvidence(ExtensionContext context, @Nullable Page page, BrowserContext browserContext)
            throws IOException {
        if (page != null && !page.isClosed()) {
            byte[] png = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));

            Allure.attachment(
                    "Screenshot",
                    "image/png",
                    new ByteArrayInputStream(png),
                    AttachmentOptions.withFileExtension("png"));
        }

        Files.createDirectories(TRACES);
        // short and unique: Class.method-hash (a full JUnit unique id can exceed the 255-char file name limit)
        String name = context.getRequiredTestClass().getSimpleName() + "."
                + context.getRequiredTestMethod().getName() + "-"
                + Integer.toHexString(context.getUniqueId().hashCode()) + ".zip";
        Path trace = TRACES.resolve(name);

        browserContext.tracing().stop(new Tracing.StopOptions().setPath(trace));

        if (!Files.exists(trace)) {
            System.err.println("⚠ Playwright trace was not written: " + trace);

            return;
        }

        try (InputStream zip = Files.newInputStream(trace)) {
            Allure.attachment("Playwright trace", "application/zip", zip, AttachmentOptions.withFileExtension("zip"));
        }
    }
}
