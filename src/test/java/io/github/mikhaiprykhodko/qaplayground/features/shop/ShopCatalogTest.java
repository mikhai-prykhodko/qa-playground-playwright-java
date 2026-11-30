package io.github.mikhaiprykhodko.qaplayground.features.shop;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * No catalog knowledge in these tests: every test first DISCOVERS what the live shop offers (ids,
 * stock, prices) and then checks it against the market's business rules.
 */
@UiTest
@Tag("market")
@DisplayName("Shop catalog")
class ShopCatalogTest {

    @BeforeEach
    void openShop(ShopPage shopPage) {
        shopPage.open();
        shopPage.waitForProducts();
    }

    @Test
    @Tag("SHOP-11")
    @DisplayName("every product opens its own detail page")
    void everyProductOpensItsPage(ShopPage shopPage, ProductPage productPage, Page page) {
        List<String> ids = shopPage.productIds();

        Assertions.assertThat(ids).as("the shop should list products").isNotEmpty();

        for (String id : ids) {
            step(id + ": the card opens a page with the same name and price", () -> {
                ProductCard.Details card = shopPage.card(id).read();

                shopPage.card(id).open();
                assertThat(page).hasURL(Pattern.compile("/shop/" + id + "$"));
                assertThat(productPage.notFound).hasCount(0);
                assertThat(productPage.title).hasText(card.name());
                assertThat(productPage.price).hasAttribute("data-amount", Money.plain(card.price()));
                page.goBack();
                shopPage.waitForProducts();
            });
        }
    }

    @Test
    @Tag("SHOP-12")
    @DisplayName("the shop shows exactly what the catalog API offers for this market")
    void shopMatchesTheCatalogApi(ShopPage shopPage, Page page, MarketContext ctx) {
        // Read (never modify) the live data the page is built from — with the HTTP client, not the browser:
        // a reload may answer from cache (304, no body), e.g. in Firefox.
        List<String> expected = step("read the products offered in " + ctx.market() + " from the API", () -> {
            APIResponse response = page.request().get("api/products.json");

            Assertions.assertThat(response.ok()).isTrue();
            JsonArray catalog = JsonParser.parseString(response.text()).getAsJsonArray();
            List<String> ids = new ArrayList<>();

            for (JsonElement element : catalog) {
                JsonObject product = element.getAsJsonObject();
                boolean offered = product.getAsJsonArray("markets").asList().stream()
                        .anyMatch(m -> m.getAsString().equals(ctx.market().code()));

                if (offered && product.getAsJsonObject("price").has(ctx.market().code())) {
                    ids.add(product.get("id").getAsString());
                }
            }

            return ids;
        });

        step(
                "the shop lists exactly those " + expected.size() + " products",
                () -> Assertions.assertThat(shopPage.productIds()).containsExactlyInAnyOrderElementsOf(expected));
    }

    @Test
    @Tag("SHOP-13")
    @DisplayName("sold-out products cannot be added to the cart")
    void soldOutCannotBeAdded(ShopPage shopPage, MarketContext ctx) {
        List<String> soldOut = shopPage.outOfStockProductIds();

        assumeFalse(soldOut.isEmpty(), "Nothing is sold out in " + ctx.market() + " right now");

        for (String id : soldOut) {
            step(id + ": the add button is disabled and says \"sold out\"", () -> {
                assertThat(shopPage.card(id).addButton).isDisabled();
                assertThat(shopPage.card(id).addButton)
                        .hasText(ctx.texts().shop().outOfStock());
            });
        }
    }

    @Test
    @Tag("SHOP-14")
    @DisplayName("sale prices follow the market rounding rule")
    void salePricesAreRounded(ShopPage shopPage, MarketContext ctx) {
        List<String> onSale = shopPage.saleProductIds();

        assumeFalse(onSale.isEmpty(), "No sale in " + ctx.market() + " right now");

        for (String id : onSale) {
            step(id + ": sale price = regular − discount, rounded", () -> {
                ProductCard card = shopPage.card(id);
                BigDecimal regular = Money.parse(card.regularPrice.getAttribute("data-amount"));
                BigDecimal percent =
                        new BigDecimal(card.badge("sale").innerText().replaceAll("\\D", ""));
                BigDecimal expected = Money.roundToStep(
                        regular.multiply(BigDecimal.valueOf(100).subtract(percent))
                                .movePointLeft(2),
                        ctx.market().roundingStep());

                Assertions.assertThat(card.priceAmount())
                        .as(id + ": " + regular + " − " + percent + "%")
                        .isEqualByComparingTo(expected);
            });
        }
    }

    @Test
    @Tag("SHOP-15")
    @DisplayName("prices are formatted in the market currency and locale")
    void pricesAreFormatted(ShopPage shopPage, MarketContext ctx) {
        ProductCard card = shopPage.card(shopPage.productIds().getFirst());

        step(
                "the price is in " + ctx.market().currency(),
                () -> assertThat(card.price)
                        .hasAttribute("data-currency", ctx.market().currency()));

        step(
                "the price is formatted for " + ctx.locale().toLanguageTag(),
                () -> Assertions.assertThat(Money.normalizeSpaces(card.price.innerText()))
                        .isEqualTo(Money.normalizeSpaces(shopPage.money(card.priceAmount()))));
    }
}
