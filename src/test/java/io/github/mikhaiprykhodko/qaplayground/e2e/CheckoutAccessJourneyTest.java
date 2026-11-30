package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Checkout requires a login. These journeys use the REAL login form (not @LoggedInAs), because they test
 * what happens around the session.
 */
@UiTest
@Tag("journey")
@DisplayName("Checkout access")
class CheckoutAccessJourneyTest {

    @BeforeEach
    void productInTheCart(ShoppingFlow shopping, CartPage cartPage) {
        shopping.openShop();
        shopping.addAnyInStockProduct();
        cartPage.open();
    }

    @Test
    @Tag("E2E-01")
    @Tag("market")
    @DisplayName("anonymous shopper is sent to login and comes back to checkout")
    void anonymousShopperLogsInAtCheckout(CheckoutFlow checkout, CheckoutPage checkoutPage) {
        checkout.startFromCart();
        checkout.loginWhenAsked(User.STANDARD);
        assertThat(checkoutPage.placeOrderButton).isVisible();
    }

    @Test
    @Tag("E2E-02")
    @DisplayName("a locked user cannot get to checkout, the cart stays intact")
    void lockedUser(CheckoutFlow checkout, LoginPage loginPage, Page page, MarketContext ctx) {
        step("try to check out as a locked user", () -> {
            checkout.startFromCart();
            loginPage.login(User.LOCKED.username(), User.LOCKED.password());
        });

        step("stays on login with the \"locked\" error, the cart is intact", () -> {
            assertThat(loginPage.error).hasText(ctx.texts().login().locked());
            assertThat(page).hasURL(Pattern.compile("/login\\?redirect="));
            assertThat(loginPage.header.cartCount).hasText("1");
        });
    }

    @Test
    @Tag("E2E-03")
    @DisplayName("logging out during checkout returns to login; logging in again resumes with the cart")
    void logoutDuringCheckout(CheckoutFlow checkout, CheckoutPage checkoutPage, Page page) {
        step("reach checkout as the standard user", () -> {
            checkout.startFromCart();
            checkout.loginWhenAsked(User.STANDARD);
        });

        step("log out: back to login, the cart is kept", () -> {
            checkoutPage.header.logout();
            assertThat(page).hasURL(Pattern.compile("/login\\?redirect=.*checkout"));
            assertThat(checkoutPage.header.cartCount).hasText("1");
        });

        step("log in as another user and buy", () -> {
            checkout.loginWhenAsked(User.ADMIN);
            Assertions.assertThat(checkout.placeOrder().orderNumber()).isNotEmpty();
        });
    }
}
