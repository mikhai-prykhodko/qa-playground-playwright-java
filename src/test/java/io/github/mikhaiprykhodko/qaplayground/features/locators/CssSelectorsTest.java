package io.github.mikhaiprykhodko.qaplayground.features.locators;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.LegacyPage;
import java.util.List;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * CSS selectors — for markup WITHOUT accessible names or test ids (legacy pages, third-party widgets),
 * and for structural queries. Prefer stable attributes (name, type, data-*) over classes; never rely on
 * generated class names.
 */
@UiTest
@DisplayName("CSS selectors")
class CssSelectorsTest {

    @BeforeEach
    void openLegacy(LegacyPage legacyPage) {
        legacyPage.open();
    }

    @Test
    @Tag("LOC-01")
    @DisplayName("attribute selectors: inputs without labels, by name and type")
    void attributeSelectors(Page page) {
        step("fill the unlabelled form by name and type", () -> {
            page.locator("form[name=\"newsletter\"] input[name=\"email\"]").fill("anna@example.com");
            page.locator("input[type=\"checkbox\"][name=\"agree\"]").check();
            page.locator("select[name=\"freq\"]").selectOption("monthly");
            page.locator("input[type=\"submit\"][value=\"Subscribe\"]").click();
        });

        step(
                "the success message right after the form confirms it",
                () -> assertThat(page.locator("form[name=\"newsletter\"] + .msg.msg-ok"))
                        .containsText("anna@example.com will receive the monthly newsletter"));
    }

    @Test
    @Tag("LOC-02")
    @DisplayName("attribute operators: prefix ^=, suffix $=, contains *=")
    void attributeOperators(Page page) {
        step(
                "^= prefix: all 6 status labels",
                () -> assertThat(page.locator("span[class^=\"lbl\"]")).hasCount(6));
        step(
                "$= suffix: the cancelled one",
                () -> assertThat(page.locator("span[class$=\"-cancelled\"]")).hasText("Cancelled"));
        step(
                "*= contains: the 3 delivered ones",
                () -> assertThat(page.locator("span[class*=\"lbl-deliv\"]")).hasCount(3));
    }

    @Test
    @Tag("LOC-03")
    @DisplayName(":has() — a row that contains a certain status")
    void hasPseudoClass(Page page) {
        Locator cancelled = page.locator("tr.ordr:has(span.lbl-cancelled)");

        assertThat(cancelled).hasCount(1);
        assertThat(cancelled.locator("button")).isDisabled(); // cancelled orders cannot be reordered
    }

    @Test
    @Tag("LOC-04")
    @DisplayName(":not() and :nth-child()/:nth-of-type()")
    void notAndNthChild(Page page) {
        Locator rows = page.locator("table.tbl > tbody > tr.ordr");
        Locator notCancelled = page.locator("table.tbl > tbody > tr.ordr:not(:has(.lbl-cancelled))");

        step(
                ":not(): every order row except the cancelled one",
                () -> assertThat(notCancelled).hasCount(rows.count() - 1));

        step(
                ":first-of-type / :nth-child(2): the date of the first order",
                () -> assertThat(page.locator("table.tbl > tbody > tr.ordr:first-of-type > td:nth-child(2)"))
                        .hasText(Pattern.compile("\\d")));
    }

    @Test
    @Tag("LOC-05")
    @DisplayName("Playwright text pseudo-classes: :text-is() exact, :has-text() substring")
    void textPseudoClasses(Page page) {
        step(
                ":text-is(): the table captioned exactly \"Order history\"",
                () -> assertThat(page.locator("table:has(> caption:text-is(\"Order history\"))"))
                        .hasCount(1));

        step(
                ":has-text(): the row containing \"Processing\"",
                () -> assertThat(page.locator("tr.ordr:has-text(\"Processing\")"))
                        .hasCount(1));
    }

    @Test
    @Tag("LOC-06")
    @DisplayName("combinators: child >, descendant, adjacent +, general sibling ~")
    void combinators(Page page, LegacyPage legacyPage) {
        legacyPage.detailsLink("A-20231").click();

        step(
                "+ adjacent sibling and descendant: the 2 items in the detail row",
                () -> assertThat(page.locator("tr.ordr:has(td:text-is(\"A-20231\")) + tr.dt")
                                .locator("table tbody tr"))
                        .hasCount(2));

        step(
                "~ general sibling: the 5 order rows after it",
                () -> assertThat(page.locator("tr.ordr:has(td:text-is(\"A-20231\")) ~ tr.ordr"))
                        .hasCount(5));
    }

    @Test
    @Tag("LOC-07")
    @DisplayName("generated class names change on every load — never use them")
    void generatedClassNames(Page page) {
        Locator bubble = page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(Pattern.compile("support chat", Pattern.CASE_INSENSITIVE)));
        String classes = "el => [...el.classList].filter(c => /^x[a-z0-9]{5}$/.test(c))";

        Object first = step("read the generated class", () -> {
            Object generated = bubble.evaluate(classes);

            Assertions.assertThat((List<?>) generated).hasSize(1);

            return generated;
        });

        step("after a reload it is a different one", () -> {
            page.reload();
            // a selector like ".xjjtzk" would break on the next run
            Assertions.assertThat(bubble.evaluate(classes)).isNotEqualTo(first);
        });
    }
}
