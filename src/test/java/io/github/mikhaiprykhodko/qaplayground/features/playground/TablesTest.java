package io.github.mikhaiprykhodko.qaplayground.features.playground;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.TablesPage;
import io.github.mikhaiprykhodko.qaplayground.pages.TablesPage.Column;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Orders table")
class TablesTest {

    private static final int TOTAL_ORDERS = 47;

    @BeforeEach
    void openTable(TablesPage tablesPage) {
        tablesPage.open();
    }

    @Test
    @Tag("TBL-01")
    @Tag("smoke")
    @DisplayName("shows the first page of 10 rows")
    void firstPage(TablesPage tablesPage) {
        assertThat(tablesPage.rows).hasCount(10);
        assertThat(tablesPage.total).containsText(String.valueOf(TOTAL_ORDERS));
        assertThat(tablesPage.pageInfo).containsText("1");
        assertThat(tablesPage.pageInfo).containsText("5");
        assertThat(tablesPage.prevPage).isDisabled();
    }

    @Test
    @Tag("TBL-02")
    @DisplayName("sorts by amount ascending and descending")
    void sortsByAmount(TablesPage tablesPage) {
        step("first click: ascending", () -> {
            tablesPage.sortBy(Column.AMOUNT);
            assertThat(tablesPage.columnHeader(Column.AMOUNT)).hasAttribute("aria-sort", "ascending");
            Assertions.assertThat(amounts(tablesPage)).isSorted();
        });

        step("second click: descending", () -> {
            tablesPage.sortBy(Column.AMOUNT);
            assertThat(tablesPage.columnHeader(Column.AMOUNT)).hasAttribute("aria-sort", "descending");
            Assertions.assertThat(amounts(tablesPage)).isSortedAccordingTo(Comparator.reverseOrder());
        });
    }

    private static List<BigDecimal> amounts(TablesPage tablesPage) {
        return tablesPage.columnValues(Column.AMOUNT).stream()
                .map(BigDecimal::new)
                .toList();
    }

    @Test
    @Tag("TBL-03")
    @DisplayName("sorts by date")
    void sortsByDate(TablesPage tablesPage) {
        tablesPage.sortBy(Column.DATE);
        Assertions.assertThat(tablesPage.columnValues(Column.DATE)).isSorted();
    }

    @Test
    @Tag("TBL-04")
    @DisplayName("filters by city")
    void filtersByCity(TablesPage tablesPage) {
        tablesPage.filter.fill("Zürich");

        step(
                "only orders from Zürich are left",
                () -> Assertions.assertThat(tablesPage.columnTexts(Column.CITY))
                        .isNotEmpty()
                        .containsOnly("Zürich"));
    }

    @Test
    @Tag("TBL-05")
    @DisplayName("shows an empty state when nothing matches")
    void emptyState(TablesPage tablesPage) {
        tablesPage.filter.fill("no-such-customer");
        assertThat(tablesPage.empty).isVisible();
        assertThat(tablesPage.rows).hasCount(0);
    }

    @Test
    @Tag("TBL-06")
    @DisplayName("paginates through all orders")
    void paginates(TablesPage tablesPage) {
        Set<String> seen = new HashSet<>();

        for (int p = 1; p <= 5; p++) {
            int pageNumber = p;

            step("collect the ids on page " + p, () -> {
                seen.addAll(tablesPage.columnTexts(Column.ID));

                if (pageNumber < 5) {
                    tablesPage.nextPage.click();
                }
            });
        }

        step("all " + TOTAL_ORDERS + " orders seen once, the last page is partial", () -> {
            Assertions.assertThat(seen).hasSize(TOTAL_ORDERS);
            assertThat(tablesPage.nextPage).isDisabled();
            assertThat(tablesPage.rows).hasCount(TOTAL_ORDERS % 10);
        });
    }

    @Test
    @Tag("TBL-07")
    @DisplayName("changes the page size")
    void pageSize(TablesPage tablesPage) {
        tablesPage.pageSize.selectOption("25");
        assertThat(tablesPage.rows).hasCount(25);
        assertThat(tablesPage.pageInfo).containsText("2");
    }

    @Test
    @Tag("TBL-08")
    @DisplayName("selects all rows on the page and deletes one row")
    void selectAllAndDelete(TablesPage tablesPage) {
        step("\"select all\" selects the 10 rows of the page", () -> {
            tablesPage.selectAll.check();
            assertThat(tablesPage.selectedInfo).containsText("10");
        });

        step("deleting a row updates the total and the selection", () -> {
            tablesPage.deleteRow("ORD-1001");
            assertThat(tablesPage.row("ORD-1001")).hasCount(0);
            assertThat(tablesPage.total).containsText(String.valueOf(TOTAL_ORDERS - 1));
            assertThat(tablesPage.selectedInfo).containsText("9");
        });
    }

    @Test
    @Tag("TBL-09")
    @Tag("market")
    @DisplayName("amounts are formatted in the market currency")
    void amountsFormatted(TablesPage tablesPage) {
        Locator amount = tablesPage.cell(tablesPage.rows.first(), Column.AMOUNT);
        BigDecimal raw = Money.parse(amount.getAttribute("data-value"));

        Assertions.assertThat(Money.normalizeSpaces(amount.innerText()))
                .isEqualTo(Money.normalizeSpaces(tablesPage.money(raw)));
    }
}
