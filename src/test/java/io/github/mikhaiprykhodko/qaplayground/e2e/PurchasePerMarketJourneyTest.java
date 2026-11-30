package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow.PlacedOrder;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.LoggedInAs;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import org.assertj.core.api.Assertions;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The same purchase in every market. Everything that is market-specific must line up: currency, totals,
 * rounding, payment methods, order number.
 */
@UiTest
@LoggedInAs(User.STANDARD)
@Tag("journey")
@Tag("critical")
@Tag("market")
@DisplayName("Purchase in every market")
class PurchasePerMarketJourneyTest {

    private AddedProduct simple;
    private @Nullable AddedProduct configured;

    @BeforeEach
    void basket(ShoppingFlow shopping) {
        // one simple product and, if the market has one, a product with options
        shopping.openShop();
        simple = shopping.addAnyInStockProduct();
        configured = shopping.addProductWithOptions(1).orElse(null);
    }

    @Test
    @Tag("E2E-09")
    @DisplayName("a full purchase follows the market rules")
    void fullPurchase(CartPage cartPage, CheckoutPage checkoutPage, CheckoutFlow checkout, MarketContext ctx) {
        Market market = ctx.market();
        BigDecimal subtotal =
                Money.round2(simple.price().add(configured == null ? BigDecimal.ZERO : configured.price()));
        BigDecimal shipping =
                subtotal.compareTo(market.freeShippingFrom()) >= 0 ? BigDecimal.ZERO : market.shippingFee();

        step("cart: subtotal, shipping and rounded total follow the market rules", () -> {
            cartPage.open();
            assertThat(cartPage.lines).hasCount(configured == null ? 1 : 2);
            assertThat(cartPage.subtotal).hasAttribute("data-amount", Money.plain(subtotal));
            assertThat(cartPage.shipping).hasAttribute("data-amount", Money.plain(shipping));
            assertThat(cartPage.total)
                    .hasAttribute(
                            "data-amount",
                            Money.plain(Money.roundToStep(subtotal.add(shipping), market.roundingStep())));
        });

        BigDecimal cartTotal = cartPage.amount(cartPage.total);

        step("checkout: the market payment methods and the same total", () -> {
            checkout.startFromCart();
            Assertions.assertThat(checkoutPage.paymentMethods()).isEqualTo(market.payments());
            assertThat(checkoutPage.total).hasText(cartPage.money(cartTotal));
        });

        step("order: market-prefixed number, cart emptied", () -> {
            PlacedOrder order = checkout.placeOrder();

            Assertions.assertThat(order.orderNumber()).matches("^ORD-" + market.name() + "-\\d{6}$");
            assertThat(checkoutPage.header.cartCount).hasText("0");
        });
    }
}
