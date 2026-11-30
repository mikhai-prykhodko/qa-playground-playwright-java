package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** The cart is kept in the browser (per market) and must survive normal shopper behaviour. */
@UiTest
@Tag("journey")
@DisplayName("Cart persistence")
class CartPersistenceJourneyTest {

    @BeforeEach
    void openShop(ShoppingFlow shopping) {
        shopping.openShop();
    }

    @Test
    @Tag("E2E-06")
    @DisplayName("survives a reload, a new tab, and logging in and out")
    void survivesReloadTabAndLogin(
            ShoppingFlow shopping,
            CartPage cartPage,
            LoginPage loginPage,
            BrowserContext context,
            Page page,
            MarketContext ctx) {
        AddedProduct product = shopping.addAnyInStockProduct(2);

        step("reload", () -> {
            page.reload();
            assertThat(cartPage.header.cartCount).hasText("2");
        });

        step("a second tab sees the same cart", () -> {
            Page tab = context.newPage();
            CartPage cartInTab = new CartPage(tab, ctx);

            cartInTab.open();
            assertThat(cartInTab.line(product.id()).stepper.input).hasValue("2");
            tab.close();
        });

        step("log in and out: the cart is not tied to the session", () -> {
            loginPage.open();
            loginPage.login(User.STANDARD.username(), User.STANDARD.password());
            assertThat(loginPage.header.loggedInUser).isVisible();
            assertThat(loginPage.header.cartCount).hasText("2");
            loginPage.header.logout();
            assertThat(loginPage.header.loginLink).isVisible();
            cartPage.open();
            assertThat(cartPage.line(product.id()).stepper.input).hasValue("2");
        });
    }

    @Test
    @Tag("E2E-07")
    @DisplayName("a change in one tab shows up in another tab after reload")
    void changeInOneTabShowsInAnother(ShoppingFlow shopping, BrowserContext context, MarketContext ctx) {
        Page tabB = context.newPage();
        CartPage cartInB = new CartPage(tabB, ctx);

        step("tab B: the cart is empty", () -> {
            cartInB.open();
            assertThat(cartInB.empty).isVisible();
        });

        // tab A (the default page, already on the shop) adds a product
        AddedProduct product = step("tab A: add a product", () -> shopping.addAnyInStockProduct());

        step("tab B: after a reload the product is in the cart", () -> {
            tabB.reload();
            assertThat(cartInB.line(product.id()).root).isVisible();
        });
        tabB.close();
    }
}
