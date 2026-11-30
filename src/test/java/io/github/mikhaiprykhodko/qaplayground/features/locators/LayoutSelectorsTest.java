package io.github.mikhaiprykhodko.qaplayground.features.locators;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.LegacyPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Layout pseudo-classes :right-of(), :left-of(), :above(), :below(), :near() — find an element by where
 * it is RENDERED relative to another. Handy for label/value layouts without any markup relation, but
 * fragile on responsive designs: use sparingly.
 */
@UiTest
@DisplayName("Layout selectors")
class LayoutSelectorsTest {

    @BeforeEach
    void openLegacy(LegacyPage legacyPage) {
        legacyPage.open();
    }

    @Test
    @Tag("LOC-14")
    @DisplayName(":right-of() — the input to the right of its caption cell")
    void rightOf(Page page) {
        Locator email = page.locator("form[name=\"newsletter\"] input:right-of(td:text-is(\"E-mail:\"))")
                .first();

        email.fill("layout@example.com");
        assertThat(page.locator("input[name=\"email\"]")).hasValue("layout@example.com");
    }

    @Test
    @Tag("LOC-15")
    @DisplayName(":below() — the first input below the \"Name:\" caption is the frequency select")
    void below(Page page) {
        Locator select = page.locator("form[name=\"newsletter\"] select:below(td:text-is(\"Name:\"))")
                .first();

        assertThat(select).hasAttribute("name", "freq");
    }

    @Test
    @Tag("LOC-16")
    @DisplayName(":right-of() sorts by distance — the closest \"Reorder\" is in the same row")
    void rightOfSortsByDistance(Page page) {
        // :near() would be wrong here: the button sits in the last column, far from the order number.
        Locator reorder = page.locator("button:text-is(\"Reorder\"):right-of(td:text-is(\"A-20412\"))")
                .first();

        assertThat(reorder).isDisabled(); // A-20412 is the cancelled order
    }

    @Test
    @Tag("LOC-17")
    @DisplayName(":near() — the Subscribe and Clear buttons sit next to each other")
    void near(Page page) {
        assertThat(page.locator("input[type=\"reset\"]:near(input[type=\"submit\"], 50)"))
                .hasValue("Clear");
    }
}
