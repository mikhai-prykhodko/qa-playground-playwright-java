package io.github.mikhaiprykhodko.qaplayground.features.cart;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Cart summary maths: VAT included in prices, shipping threshold, market rounding. */
@UiTest
@Tag("market")
@DisplayName("Cart calculations")
class CartCalculationsTest {

    @BeforeEach
    void openShop(ShoppingFlow shopping) {
        shopping.openShop();
    }

    @Test
    @Tag("CART-01")
    @DisplayName("charges shipping below the free-shipping threshold")
    void chargesShippingBelowThreshold(ShoppingFlow shopping, ShopPage shopPage, CartPage cartPage, MarketContext ctx) {
        Market market = ctx.market();
        AddedProduct product = shopping.addCheapestProductBelow(market.freeShippingFrom());
        BigDecimal price = product.price();

        step(
                "the header counts 1 item",
                () -> assertThat(shopPage.header.cartCount).hasText("1"));

        step("the cart shows the line, subtotal and the included VAT", () -> {
            cartPage.open();
            assertThat(cartPage.line(product.id()).root).isVisible();
            assertThat(cartPage.subtotal).hasAttribute("data-amount", Money.plain(price));
            assertThat(cartPage.vat).hasAttribute("data-amount", Money.plain(Money.vatOf(price, market.vatRate())));
        });

        step("shipping is charged, the total is rounded for the market", () -> {
            assertThat(cartPage.shipping).hasAttribute("data-amount", Money.plain(market.shippingFee()));
            assertThat(cartPage.total)
                    .hasAttribute(
                            "data-amount",
                            Money.plain(Money.roundToStep(price.add(market.shippingFee()), market.roundingStep())));
            assertThat(cartPage.freeShippingHint).isVisible();
        });
    }

    @Test
    @Tag("CART-02")
    @DisplayName("shipping is free at or above the threshold")
    void shippingIsFreeAtOrAboveThreshold(ShoppingFlow shopping, CartPage cartPage, MarketContext ctx) {
        Market market = ctx.market();
        AddedProduct product = shopping.addAnyInStockProduct();
        int quantity = Math.min(
                99,
                market.freeShippingFrom()
                        .divide(product.price(), 0, RoundingMode.CEILING)
                        .intValueExact());
        BigDecimal subtotal = Money.round2(product.price().multiply(BigDecimal.valueOf(quantity)));

        step("raise the quantity to " + quantity + " to reach the threshold", () -> {
            cartPage.open();
            cartPage.line(product.id()).stepper.set(quantity);
            assertThat(cartPage.subtotal).hasAttribute("data-amount", Money.plain(subtotal));
        });

        step("shipping is free, the total is the subtotal", () -> {
            assertThat(cartPage.shipping).hasText(ctx.texts().cart().free());
            assertThat(cartPage.total)
                    .hasAttribute("data-amount", Money.plain(Money.roundToStep(subtotal, market.roundingStep())));
        });
    }

    @Test
    @Tag("CART-03")
    @DisplayName("carts are isolated per market")
    void cartsAreIsolatedPerMarket(
            ShoppingFlow shopping, ShopPage shopPage, CartPage cartPage, Page page, MarketContext ctx) {
        Market other = ctx.market() == Market.UK ? Market.CH : Market.UK;

        step("add a product in " + ctx.market(), () -> {
            shopping.addAnyInStockProduct();
            assertThat(shopPage.header.cartCount).hasText("1");
        });

        step("the " + other + " cart is empty", () -> {
            shopPage.header.switchMarket(other);
            assertThat(page).hasURL(Pattern.compile("/" + other.code() + "/"));
            assertThat(shopPage.header.cartCount).hasText("0");
        });

        step("back in " + ctx.market() + ", the product is still there", () -> {
            cartPage.open();
            assertThat(cartPage.lines).hasCount(1);
        });
    }

    /**
     * Boundary value: free shipping must start EXACTLY at the threshold (>=, not >). The live catalog has
     * no prices that add up to the threshold exactly, so here the test controls the data: the products
     * API is mocked with one product priced at half the threshold.
     */
    @Nested
    @DisplayName("Free-shipping boundary (controlled data)")
    class FreeShippingBoundary {

        @BeforeEach
        void mockOneProductAtHalfTheThreshold(Page page, MarketContext ctx) {
            BigDecimal half = ctx.market().freeShippingFrom().divide(BigDecimal.TWO, 2, RoundingMode.HALF_UP);
            String market = ctx.market().code();

            page.route(
                    "**/api/products.json",
                    route -> route.fulfill(new com.microsoft.playwright.Route.FulfillOptions()
                            .setContentType("application/json")
                            .setBody("""
                            [{"id":"p-boundary","icon":"gift","category":"home",
                              "name":{"en":"Boundary item","de":"Grenzwert-Artikel","fr":"Article limite","it":"Articolo limite"},
                              "description":{"en":"Test","de":"Test","fr":"Test","it":"Test"},
                              "price":{"%s":%s},"stock":10,"markets":["%s"],"specs":[],"reviews":[]}]""".formatted(market, half.toPlainString(), market))));
        }

        @Test
        @Tag("CART-04")
        @DisplayName("shipping is charged one item below and free exactly at the threshold")
        void boundary(ShopPage shopPage, CartPage cartPage, MarketContext ctx) {
            step("one item (half the threshold): shipping is charged", () -> {
                shopPage.open();
                shopPage.waitForProducts();
                shopPage.addToCart("p-boundary");
                cartPage.open();
                assertThat(cartPage.shipping)
                        .hasAttribute("data-amount", Money.plain(ctx.market().shippingFee()));
            });

            step("two items (exactly the threshold): shipping is free", () -> {
                cartPage.line("p-boundary").stepper.increaseButton.click();
                assertThat(cartPage.subtotal)
                        .hasAttribute("data-amount", Money.plain(ctx.market().freeShippingFrom()));
                assertThat(cartPage.shipping).hasText(ctx.texts().cart().free());
            });
        }
    }
}
