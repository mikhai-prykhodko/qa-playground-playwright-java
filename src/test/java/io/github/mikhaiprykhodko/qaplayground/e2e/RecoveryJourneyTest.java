package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.LoggedInAs;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Resilience: the products API fails on the first try. The shopper retries and the purchase continues
 * normally — nothing from the failed attempt leaks into the flow.
 */
@UiTest
@LoggedInAs(User.STANDARD)
@Tag("journey")
@DisplayName("Recovering from a failed catalog load")
class RecoveryJourneyTest {

    private final AtomicInteger apiCalls = new AtomicInteger();

    @BeforeEach
    void failTheFirstCatalogRequest(Page page, ShopPage shopPage) {
        page.route("**/api/products.json", route -> {
            if (apiCalls.incrementAndGet() == 1) {
                route.fulfill(new Route.FulfillOptions().setStatus(503).setBody("Service Unavailable"));
            } else {
                route.resume();
            }
        });
        shopPage.open();
    }

    @Test
    @Tag("E2E-12")
    @DisplayName("shopper retries after an error and still buys")
    void retriesAndBuys(ShopPage shopPage, ShoppingFlow shopping, CartPage cartPage, CheckoutFlow checkout) {
        step("the shop shows an error with a retry button", () -> {
            assertThat(shopPage.error).isVisible();
            assertThat(shopPage.grid).hasCount(0);
        });

        step("retry loads the catalog", () -> {
            shopPage.retry.click();
            shopPage.waitForProducts();
            Assertions.assertThat(apiCalls.get()).isEqualTo(2);
        });

        step("the purchase works as usual", () -> {
            shopping.addAnyInStockProduct();
            cartPage.open();
            checkout.startFromCart();
            Assertions.assertThat(checkout.placeOrder().orderNumber()).isNotEmpty();
        });
    }
}
