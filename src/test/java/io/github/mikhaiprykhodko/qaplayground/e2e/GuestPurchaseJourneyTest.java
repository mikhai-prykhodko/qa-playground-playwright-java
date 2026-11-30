package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.CartLine;
import io.github.mikhaiprykhodko.qaplayground.components.Header.NavItem;
import io.github.mikhaiprykhodko.qaplayground.components.MiniCart;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow.PlacedOrder;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.HomePage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** The main revenue path, as a first-time visitor takes it. */
@UiTest
@Tag("journey")
@Tag("critical")
@Tag("smoke")
@Tag("market")
@DisplayName("Guest purchase")
class GuestPurchaseJourneyTest {

    @BeforeEach
    void guestArrivesAndGoesToTheShop(HomePage homePage, ShopPage shopPage) {
        homePage.open();
        homePage.header.navLink(NavItem.SHOP).click();
        shopPage.waitForProducts();
    }

    @Test
    @Tag("E2E-11")
    @DisplayName("guest narrows the catalog, configures a product, logs in at checkout and buys")
    void guestBuys(
            ShopPage shopPage,
            CartPage cartPage,
            ShoppingFlow shopping,
            CheckoutFlow checkout,
            Page page,
            MarketContext ctx) {
        step("narrow the catalog: in stock only, cheapest first", () -> {
            shopPage.filters.availability.checkbox("in-stock").check();
            shopPage.sortSelect.selectOption("price-asc");
            assertThat(shopPage.grid.locator("[data-stock=\"out\"]")).hasCount(0);
        });

        AddedProduct added = step(
                "configure and add a product (a simple one if none has options)",
                () -> shopping.addProductWithOptions(2).orElseGet(() -> shopping.addAnyInStockProduct(2)));

        step("check the mini-cart, then go to the cart", () -> {
            MiniCart miniCart = shopPage.header.miniCart;

            assertThat(miniCart.count).hasText("2");
            miniCart.open();
            assertThat(miniCart.line(added.id()).stepper.input).hasValue("2");
            miniCart.viewCartLink.click();
            assertThat(page).hasURL(Pattern.compile("/cart$"));
        });

        step("change my mind: reduce the quantity to 1", () -> {
            CartLine line = cartPage.line(added.id());

            line.stepper.decreaseButton.click();
            assertThat(line.stepper.input).hasValue("1");
            assertThat(cartPage.subtotal).hasAttribute("data-amount", Money.plain(added.price()));
        });

        PlacedOrder order = step("check out: log in when asked, then place the order", () -> {
            checkout.startFromCart();
            checkout.loginWhenAsked(User.STANDARD);

            return checkout.placeOrder();
        });

        step("see the confirmation and an empty cart", () -> {
            Assertions.assertThat(order.orderNumber())
                    .matches("^ORD-" + ctx.market().name() + "-\\d{6}$");
            assertThat(cartPage.header.cartCount).hasText("0");
            cartPage.open();
            assertThat(cartPage.empty).isVisible();
        });
    }
}
