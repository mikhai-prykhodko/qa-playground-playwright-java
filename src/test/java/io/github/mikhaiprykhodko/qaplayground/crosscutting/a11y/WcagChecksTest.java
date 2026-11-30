package io.github.mikhaiprykhodko.qaplayground.crosscutting.a11y;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.a11y.WcagCheck;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.SitePages;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import java.util.List;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Page-wide WCAG checks that axe-core does not cover, on EVERY page of the site: one test per check,
 * one row per page. The checks know nothing about the pages: whatever fails here is a real accessibility
 * problem (known ones are in KnownIssues, scoped to their page with {@code onlyFor("/help")}).
 */
@UiTest
@Tag("a11y")
@DisplayName("WCAG checks")
class WcagChecksTest {

    static Stream<String> pages() {
        return SitePages.ALL.stream();
    }

    private static void verify(WcagCheck check, String path, Page page, MarketContext ctx) {
        check.prepare(page);
        SitePageOpener.open(path, page, ctx);

        List<String> problems = check.check(page, page.getByRole(AriaRole.MAIN));

        Assertions.assertThat(problems)
                .as("%s (WCAG %s) on /%s:%n%s", check.title(), check.wcag(), path, String.join("\n", problems))
                .isEmpty();
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-01")
    @DisplayName("fields have a visible label, not just a placeholder (WCAG 3.3.2)")
    void placeholderAsLabel(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.PLACEHOLDER_AS_LABEL, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-02")
    @DisplayName("personal-data fields declare autocomplete (WCAG 1.3.5)")
    void autocomplete(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.AUTOCOMPLETE, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-03")
    @DisplayName("fields marked * are required for assistive tech too (WCAG 3.3.2)")
    void requiredAnnounced(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.REQUIRED_ANNOUNCED, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-04")
    @DisplayName("alt texts describe, decorative images are hidden (WCAG 1.1.1)")
    void altTextQuality(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.ALT_TEXT_QUALITY, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-05")
    @DisplayName("everything clickable is keyboard-focusable (WCAG 2.1.1)")
    void clickableNotFocusable(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.CLICKABLE_NOT_FOCUSABLE, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-06")
    @DisplayName("heading levels are not skipped (WCAG 1.3.1)")
    void headingOrder(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.HEADING_ORDER, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-07")
    @DisplayName("link texts say where they go (WCAG 2.4.4)")
    void linkPurpose(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.LINK_PURPOSE, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-08")
    @DisplayName("links opening a new tab say so (WCAG 3.2.5)")
    void newWindowWarning(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.NEW_WINDOW_WARNING, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-09")
    @DisplayName("auto-updating content can be paused (WCAG 2.2.2)")
    void autoUpdatingContent(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.AUTO_UPDATING_CONTENT, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-10")
    @DisplayName("animations stop when reduced motion is preferred (WCAG 2.3.3)")
    void reducedMotion(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.REDUCED_MOTION, path, page, ctx);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("WCAG-11")
    @DisplayName("no horizontal scrolling at 320px width (WCAG 1.4.10)")
    void reflow(String path, Page page, MarketContext ctx) {
        verify(WcagCheck.REFLOW, path, page, ctx);
    }
}
