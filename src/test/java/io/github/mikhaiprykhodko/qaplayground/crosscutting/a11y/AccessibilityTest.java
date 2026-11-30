package io.github.mikhaiprykhodko.qaplayground.crosscutting.a11y;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.deque.html.axecore.results.AxeResults;
import com.deque.html.axecore.results.Rule;
import com.google.gson.GsonBuilder;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.SitePages;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.qameta.allure.Allure;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * axe-core scan of every page (WCAG 2.0–2.2, levels A and AA). Serious and critical violations fail the
 * test, all violations are attached as JSON; what axe cannot decide ("incomplete") is listed as needing
 * a manual review.
 */
@UiTest
@Tag("a11y")
@DisplayName("Accessibility (axe-core)")
class AccessibilityTest {

    private static final List<String> WCAG_TAGS = List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa");
    private static final Set<String> BLOCKING = Set.of("serious", "critical");

    static Stream<String> pages() {
        return SitePages.ALL.stream().filter(p -> !"product".equals(p));
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("A11Y-01")
    @DisplayName("every page has no serious or critical violations")
    void page(String path, Page page, MarketContext ctx) {
        SitePageOpener.open(path, page, ctx);
        assertNoSeriousViolations(page);
    }

    @Test
    @Tag("A11Y-02")
    @DisplayName("product page (first product in the shop) has no serious or critical violations")
    void productPage(Page page, MarketContext ctx) {
        SitePageOpener.open("product", page, ctx);
        assertNoSeriousViolations(page);
    }

    private static void assertNoSeriousViolations(Page page) {
        AxeResults results = new AxeBuilder(page).withTags(WCAG_TAGS).analyze();

        Allure.attachment(
                "axe-violations.json",
                new GsonBuilder().setPrettyPrinting().create().toJson(results.getViolations()));

        results.getIncomplete().stream()
                .filter(rule -> BLOCKING.contains(rule.getImpact()))
                .forEach(rule -> Allure.parameter(
                        "needs manual review: " + rule.getId(),
                        rule.getHelp() + " (" + rule.getNodes().size() + " nodes)"));

        List<String> serious = results.getViolations().stream()
                .filter(rule -> BLOCKING.contains(rule.getImpact()))
                .map(AccessibilityTest::summary)
                .toList();

        Assertions.assertThat(serious).as(String.join("\n", serious)).isEmpty();
    }

    private static String summary(Rule rule) {
        return rule.getId() + ": " + rule.getHelp() + " (" + rule.getNodes().size() + " nodes)";
    }
}
