package io.github.mikhaiprykhodko.qaplayground.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.components.CookieBanner;
import io.github.mikhaiprykhodko.qaplayground.components.Footer;
import io.github.mikhaiprykhodko.qaplayground.components.Header;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Base for page objects. Conventions (same as the TS repo):
 *
 * <ul>
 *   <li>Elements are {@code public final Locator} fields; methods only for elements that need a
 *       parameter, and for actions. No getters.
 *   <li>Fields may use {@code page} and {@code ctx}: Java runs field initializers after this
 *       constructor, so they are set by then.
 *   <li>Every subclass has the one-line constructor {@code super(page, ctx)} — Java requires it.
 * </ul>
 */
public abstract class BasePage {

    protected final Page page;
    protected final MarketContext ctx;

    public final Header header;
    public final CookieBanner cookieBanner;
    public final Footer footer;
    public final Locator title;

    protected BasePage(Page page, MarketContext ctx) {
        this.page = page;
        this.ctx = ctx;
        this.header = new Header(page.getByTestId("header"));
        this.cookieBanner = new CookieBanner(page.getByTestId("cookie-banner"));
        this.footer = new Footer(page.getByRole(AriaRole.CONTENTINFO));
        this.title = page.getByTestId("page-title");
    }

    /** Path under /{market}/{lang}, e.g. "forms". Empty = home. */
    protected abstract String path();

    /** URL relative to the base URL, e.g. "ch/de/forms". */
    public String url() {
        return ctx.urlPrefix() + (path().isEmpty() ? "" : "/" + path());
    }

    /**
     * Formats an amount as the current market should display it — with the BROWSER's own Intl, not
     * Java's: their locale data differ (e.g. fr-CH), and the app formats with the browser.
     */
    public String money(BigDecimal amount) {
        return money(amount, ctx.locale());
    }

    /** Formats an amount for another locale of the market (after a language switch). */
    public String money(BigDecimal amount, Locale locale) {
        return (String) requireNonNull(page.evaluate(
                "([amount, locale, currency]) =>"
                        + " new Intl.NumberFormat(locale, { style: 'currency', currency }).format(amount)",
                List.of(
                        amount.doubleValue(),
                        locale.toLanguageTag(),
                        ctx.market().currency())));
    }

    /** Opens the page and waits until its title is shown. */
    public void open() {
        Allure.step("Open /" + url(), () -> {
            page.navigate(url());
            assertThat(title).isVisible();
        });
    }
}
