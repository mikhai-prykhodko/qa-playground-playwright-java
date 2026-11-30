package io.github.mikhaiprykhodko.qaplayground.junit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Marks a UI test class: every test gets a fresh browser context and page for the configured
 * market, language and browser, and can declare what it needs as parameters:
 *
 * <pre>{@code
 * @UiTest
 * class LoginTest {
 *     @Test
 *     void logsIn(LoginPage loginPage, MarketContext ctx) { … }
 * }
 * }</pre>
 *
 * <p>Like the fixtures of the TS repo. Resolvable parameters: any page object or flow, {@code Page},
 * {@code BrowserContext}, {@code Browser} and {@code MarketContext}.
 *
 * <p>Also applies the reference-market rule ({@link ReferenceMarketCondition}) and the known-issues
 * register ({@link KnownIssueExtension}).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ExtendWith({ReferenceMarketCondition.class, PlaywrightExtension.class, KnownIssueExtension.class})
public @interface UiTest {}
