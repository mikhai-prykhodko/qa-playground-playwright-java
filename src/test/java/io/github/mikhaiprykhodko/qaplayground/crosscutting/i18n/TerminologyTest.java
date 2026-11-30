package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.components.MiniCart;
import io.github.mikhaiprykhodko.qaplayground.data.Localization;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.LoggedInAs;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Terminology: one concept, one word — everywhere it appears. A shop that says "Warenkorb" in the header
 * but "Einkaufswagen" on the cart page confuses users and support.
 */
@UiTest
@LoggedInAs(User.STANDARD)
@Tag("i18n")
@Tag("market")
@DisplayName("Consistent terminology")
class TerminologyTest {

    @BeforeEach
    void productInTheCart(ShoppingFlow shopping) {
        shopping.openShop();
        shopping.addAnyInStockProduct();
    }

    @Test
    @Tag("I18N-08")
    @DisplayName("\"cart\" uses the glossary term in the header, mini-cart and cart page")
    void cartTerm(ShopPage shopPage, CartPage cartPage, MarketContext ctx) {
        Pattern term = Localization.GLOSSARY.get(ctx.lang()).cart();
        MiniCart miniCart = shopPage.header.miniCart;

        step("header: " + term, () -> assertThat(miniCart.toggle).hasText(term));

        step("mini-cart: " + term + " as its name and on its link", () -> {
            miniCart.open();
            assertThat(miniCart.panel.getByRole(AriaRole.DIALOG).or(miniCart.panel))
                    .hasAttribute("aria-label", term);
            assertThat(miniCart.viewCartLink).hasText(term);
            miniCart.close();
        });

        step("cart page: " + term + " as its title", () -> {
            cartPage.open();
            assertThat(cartPage.title).hasText(term);
        });
    }

    @Test
    @Tag("I18N-09")
    @DisplayName("\"checkout\" uses the glossary term on the button and the checkout page")
    void checkoutTerm(CartPage cartPage, CheckoutPage checkoutPage, MarketContext ctx) {
        Pattern term = Localization.GLOSSARY.get(ctx.lang()).checkout();

        step("cart button: " + term, () -> {
            cartPage.open();
            assertThat(cartPage.checkoutButton).hasText(term);
        });

        step("checkout page title: " + term, () -> {
            cartPage.checkoutButton.click();
            assertThat(checkoutPage.title).hasText(term);
        });
    }
}
