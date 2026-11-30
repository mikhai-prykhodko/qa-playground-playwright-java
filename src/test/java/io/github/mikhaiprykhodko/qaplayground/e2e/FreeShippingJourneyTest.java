package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import io.github.mikhaiprykhodko.qaplayground.components.CartLine;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * A shopper below the free-shipping threshold keeps adding until shipping is free. The hint, shipping
 * line and total must follow every step.
 */
@UiTest
@Tag("journey")
@Tag("market")
@DisplayName("Free shipping threshold")
class FreeShippingJourneyTest {

    private AddedProduct product;

    @BeforeEach
    void oneProductBelowTheThreshold(ShoppingFlow shopping, CartPage cartPage, MarketContext ctx) {
        shopping.openShop();
        product = shopping.addCheapestProductBelow(ctx.market().freeShippingFrom());
        cartPage.open();
    }

    @Test
    @Tag("E2E-05")
    @DisplayName("raising the quantity until shipping becomes free, and back")
    void raiseUntilFreeAndBack(CartPage cartPage, MarketContext ctx) {
        Market market = ctx.market();
        CartLine line = cartPage.line(product.id());

        step("below the threshold: fee charged, hint shown", () -> {
            assertThat(cartPage.shipping).hasAttribute("data-amount", Money.plain(market.shippingFee()));
            assertThat(cartPage.freeShippingHint).containsText(cartPage.money(market.freeShippingFrom()));
        });

        step("add one more at a time until the threshold is reached", () -> {
            int quantity = 1;

            while (subtotal(quantity).compareTo(market.freeShippingFrom()) < 0 && quantity < 99) {
                line.stepper.increaseButton.click();
                quantity++;
                assertThat(line.stepper.input).hasValue(String.valueOf(quantity));

                BigDecimal subtotal = subtotal(quantity);
                BigDecimal fee =
                        subtotal.compareTo(market.freeShippingFrom()) >= 0 ? BigDecimal.ZERO : market.shippingFee();

                assertThat(cartPage.subtotal).hasAttribute("data-amount", Money.plain(subtotal));
                assertThat(cartPage.total)
                        .hasAttribute(
                                "data-amount",
                                Money.plain(Money.roundToStep(subtotal.add(fee), market.roundingStep())));
            }
        });

        step("at the threshold: shipping free, hint gone", () -> {
            assertThat(cartPage.shipping).hasText(ctx.texts().cart().free());
            assertThat(cartPage.freeShippingHint).isHidden();
        });

        step("one less: back below the threshold, fee returns", () -> {
            line.stepper.decreaseButton.click();
            assertThat(cartPage.shipping).hasAttribute("data-amount", Money.plain(market.shippingFee()));
            assertThat(cartPage.freeShippingHint).isVisible();
        });
    }

    private BigDecimal subtotal(int quantity) {
        return Money.round2(product.price().multiply(BigDecimal.valueOf(quantity)));
    }
}
