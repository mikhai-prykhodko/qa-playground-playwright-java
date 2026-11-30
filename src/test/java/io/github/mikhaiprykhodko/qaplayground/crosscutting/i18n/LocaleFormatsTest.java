package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.mikhaiprykhodko.qaplayground.data.Localization;
import io.github.mikhaiprykhodko.qaplayground.data.Localization.MoneyFormat;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.pages.TablesPage;
import io.github.mikhaiprykhodko.qaplayground.pages.TablesPage.Column;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Number, currency and date formats per market — checked against written rules (currency symbol
 * position, decimal and grouping separators), not against a library.
 */
@UiTest
@Tag("i18n")
@Tag("market")
@DisplayName("Locale formats")
class LocaleFormatsTest {

    private static MoneyFormat format(MarketContext ctx) {
        return Localization.moneyFormat(ctx)
                .orElseThrow(() -> new IllegalStateException("No money format rule for " + ctx));
    }

    @Test
    @Tag("I18N-01")
    @DisplayName("prices: currency position and decimal separator")
    void prices(ShoppingFlow shopping, ShopPage shopPage, MarketContext ctx) {
        shopping.openShop();

        for (String text : shopPage.cards.getByTestId("product-price").allInnerTexts()) {
            Assertions.assertThat(Money.normalizeSpaces(text))
                    .as("price \"" + text + "\"")
                    .matches(format(ctx).pattern());
        }
    }

    @Test
    @Tag("I18N-02")
    @DisplayName("large amounts use the thousands separator of the locale")
    void thousandsSeparator(ShoppingFlow shopping, CartPage cartPage, MarketContext ctx) {
        MoneyFormat format = format(ctx);

        shopping.openShop();
        AddedProduct product = shopping.addAnyInStockProduct();

        BigDecimal amount = step("99 items push the total above 1000", () -> {
            cartPage.open();
            cartPage.line(product.id()).stepper.set(99);
            assertThat(cartPage.total).not().hasAttribute("data-amount", Money.plain(product.price()));
            BigDecimal value = cartPage.amount(cartPage.total);

            assumeTrue(value.compareTo(BigDecimal.valueOf(1000)) > 0, "The cheapest product ×99 stays below 1000");

            return value;
        });
        String total = Money.normalizeSpaces(cartPage.total.innerText());

        step(
                "\"" + total + "\" has the " + ctx + " currency format",
                () -> Assertions.assertThat(total).matches(format.pattern()));

        step("thousands are grouped as " + ctx + " requires", () -> {
            // a separator is only required once the integer part is long enough for this locale
            int integerDigits = amount.toBigInteger().toString().length();

            if (integerDigits >= 3 + format.minGroupingDigits()) {
                Assertions.assertThat(total).containsPattern(format.group());
            } else {
                Assertions.assertThat(total)
                        .as(integerDigits + " digits are not grouped in " + ctx)
                        .doesNotContainPattern(format.group());
            }
        });
    }

    @Test
    @Tag("I18N-03")
    @DisplayName("dates follow the market format")
    void dates(TablesPage tablesPage, MarketContext ctx) {
        tablesPage.open();

        for (String date : tablesPage.columnTexts(Column.DATE)) {
            Assertions.assertThat(date.trim())
                    .as("date \"" + date + "\"")
                    .matches(Localization.DATE_FORMAT.get(ctx.market()));
        }
    }
}
