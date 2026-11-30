package io.github.mikhaiprykhodko.qaplayground.pages;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Locale;

public final class TablesPage extends BasePage {

    @SuppressWarnings("unused") // every column of the table, not only the ones tests read
    public enum Column {
        ID,
        CUSTOMER,
        CITY,
        DATE,
        AMOUNT,
        STATUS;

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Locator rows = page.getByTestId("order-row");
    public final Locator filter = page.getByTestId("table-filter");
    public final Locator total = page.getByTestId("table-total");
    public final Locator selectedInfo = page.getByTestId("table-selected");
    public final Locator selectAll = page.getByTestId("select-all");
    public final Locator empty = page.getByTestId("table-empty");
    public final Locator pageSize = page.getByTestId("page-size");
    public final Locator pageInfo = page.getByTestId("page-info");
    public final Locator nextPage = page.getByTestId("page-next");
    public final Locator prevPage = page.getByTestId("page-prev");

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public TablesPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "tables";
    }

    public Locator columnHeader(Column column) {
        return page.getByTestId("col-" + column.key());
    }

    @Step("Sort by {column}")
    public void sortBy(Column column) {
        columnHeader(column).getByRole(AriaRole.BUTTON).click();
    }

    public Locator row(String orderId) {
        return page.locator("[data-testid=\"order-row\"][data-order-id=\"" + orderId + "\"]");
    }

    public Locator cell(Locator row, Column column) {
        return row.locator("[data-col=\"" + column.key() + "\"]");
    }

    /** Text values of one column on the current page. */
    @Step("Read the {column} column")
    public List<String> columnTexts(Column column) {
        return rows.locator("[data-col=\"" + column.key() + "\"]").allTextContents();
    }

    /** Raw (unformatted) values — the data-value attribute when present, else the text. */
    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON
    public List<String> columnValues(Column column) {
        return (List<String>) requireNonNull(rows.locator("[data-col=\"" + column.key() + "\"]")
                .evaluateAll("cells => cells.map(c => c.getAttribute('data-value') ?? c.textContent ?? '')"));
    }

    @Step("Delete order {orderId}")
    public void deleteRow(String orderId) {
        row(orderId).getByRole(AriaRole.BUTTON).click();
    }
}
