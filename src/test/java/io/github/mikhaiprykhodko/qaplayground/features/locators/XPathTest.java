package io.github.mikhaiprykhodko.qaplayground.features.locators;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.LegacyPage;
import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * XPath — the last resort, but sometimes the only tool: it can walk UP the tree (ancestor), SIDEWAYS
 * (following/preceding-sibling) and do arithmetic (find a column by its header). Typical in old
 * enterprise tables and forms. The LegacyPage page object wraps these.
 */
@UiTest
@DisplayName("XPath")
class XPathTest {

    private static final Pattern AMOUNT = Pattern.compile("[\\d.,’']+");

    @BeforeEach
    void openLegacy(LegacyPage legacyPage) {
        legacyPage.open();
    }

    @Test
    @Tag("LOC-24")
    @DisplayName("a row by the text of its first cell")
    void rowByFirstCell(LegacyPage legacyPage) {
        assertThat(legacyPage.orderRow("A-20598")).hasCount(1);
        assertThat(legacyPage.orderRow("A-20598")).containsText("Shipped");
    }

    @Test
    @Tag("LOC-25")
    @DisplayName("a cell by row AND column header — survives reordered columns")
    void cellByRowAndHeader(LegacyPage legacyPage, Page page) {
        step("the page object: Items and Status of A-20598", () -> {
            assertThat(legacyPage.orderCell("A-20598", "Items")).hasText("6");
            assertThat(legacyPage.orderCell("A-20598", "Status")).hasText("Shipped");
        });

        step("the same query written inline finds the same Total", () -> {
            Locator total = page.locator("xpath=//table[caption='Order history']/tbody/tr[td[1]='A-20598']"
                    + "/td[count(//table[caption='Order history']/thead/tr/th[.='Total']/preceding-sibling::th) + 1]");

            assertThat(total).hasText(legacyPage.orderCell("A-20598", "Total").innerText());
        });
    }

    @Test
    @Tag("LOC-26")
    @DisplayName("following-sibling: the details row after an order row")
    void followingSibling(LegacyPage legacyPage) {
        step(
                "no details row before expanding",
                () -> assertThat(legacyPage.detailsRow("A-20598")).hasCount(0));

        step("after expanding, the following sibling row holds the 3 items", () -> {
            legacyPage.detailsLink("A-20598").click();
            assertThat(legacyPage.detailsRow("A-20598")).isVisible();
            assertThat(legacyPage.detailItems("A-20598")).hasCount(3);
            assertThat(legacyPage.detailsLink("A-20598")).hasText("Hide");
        });
    }

    @Test
    @Tag("LOC-27")
    @DisplayName("ancestor: from a nested cell back up to its order row")
    void ancestor(LegacyPage legacyPage, Page page) {
        legacyPage.detailsLink("A-20598").click();

        // start at an item SKU in the nested table, climb to the detail row, then step to the order row before it
        Locator orderRow = page.locator(
                "xpath=//td[normalize-space()='MG-35']/ancestor::tr[contains(@class,'dt')]/preceding-sibling::tr[1]");

        assertThat(orderRow.locator("td").first()).hasText("A-20598");
    }

    @Test
    @Tag("LOC-28")
    @DisplayName("a form field found from the caption text in the next cell")
    void fieldFromCaption(LegacyPage legacyPage) {
        // no <label>, no id — only the visible caption "Name:" in a neighbouring <td>
        legacyPage.nameByCaption.fill("Anna Müller");
        assertThat(legacyPage.newsletter.locator("input[name=\"fullname\"]")).hasValue("Anna Müller");
    }

    @Test
    @Tag("LOC-29")
    @DisplayName("the lifetime total equals the sum of non-cancelled orders")
    void lifetimeTotal(LegacyPage legacyPage) {
        BigDecimal sum = step("add up the totals of the non-cancelled orders", () -> {
            BigDecimal total = BigDecimal.ZERO;

            for (int i = 0; i < legacyPage.orderRows.count(); i++) {
                Locator row = legacyPage.orderRows.nth(i);

                if (row.locator(".lbl-cancelled").count() == 0) {
                    total = total.add(amount(row.locator("xpath=td[4]").innerText()));
                }
            }

            return total;
        });

        step(
                "the lifetime total shown equals " + sum,
                () -> Assertions.assertThat(amount(legacyPage.lifetimeTotal.innerText()))
                        .isEqualByComparingTo(sum));
    }

    /** "CHF 1’234.50" → 1234.50 */
    private static BigDecimal amount(String text) {
        Matcher match = AMOUNT.matcher(text);

        return match.find() ? new BigDecimal(match.group().replaceAll("[’',]", "")) : BigDecimal.ZERO;
    }
}
