package io.github.mikhaiprykhodko.qaplayground.features.cart;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.CartLine;
import io.github.mikhaiprykhodko.qaplayground.components.MiniCart;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The header mini-cart and the cart page render the SAME CartLine component. These tests prove the page
 * objects keep the two containers apart.
 */
@UiTest
@DisplayName("Mini-cart")
class MiniCartTest {

    @BeforeEach
    void openShop(ShopPage shopPage) {
        shopPage.open();
        shopPage.waitForProducts();
    }

    @Test
    @Tag("CART-05")
    @Tag("market")
    @DisplayName("shows added products and updates count and subtotal")
    void showsAddedProducts(ShopPage shopPage) {
        String id = shopPage.directlyAddableProductIds().getFirst();
        BigDecimal price = shopPage.card(id).read().price();

        shopPage.addToCart(id);

        MiniCart miniCart = shopPage.header.miniCart;
        CartLine line = miniCart.line(id);

        step("the mini-cart shows the product and its price as subtotal", () -> {
            miniCart.open();
            assertThat(line.root).isVisible();
            assertThat(miniCart.subtotal).hasAttribute("data-amount", Money.plain(price));
        });

        step("increasing the quantity: count 2, subtotal doubles", () -> {
            line.stepper.increaseButton.click();
            assertThat(miniCart.count).hasText("2");
            assertThat(miniCart.subtotal)
                    .hasAttribute("data-amount", Money.plain(Money.round2(price.multiply(BigDecimal.TWO))));
        });

        step("removing the line: the mini-cart is empty, count 0", () -> {
            line.removeButton.click();
            assertThat(miniCart.empty).isVisible();
            assertThat(miniCart.count).hasText("0");
        });
    }

    @Test
    @Tag("CART-06")
    @DisplayName("closes with Escape, outside click and the close button")
    void closes(ShopPage shopPage, Page page) {
        MiniCart miniCart = shopPage.header.miniCart;

        step("Escape closes it", () -> {
            miniCart.open();
            page.keyboard().press("Escape");
            assertThat(miniCart.panel).isHidden();
        });

        step("a click outside closes it", () -> {
            miniCart.open();
            shopPage.title.click();
            assertThat(miniCart.panel).isHidden();
        });

        step("the close button closes it", () -> {
            miniCart.open();
            miniCart.close();
            assertThat(miniCart.toggle).hasAttribute("aria-expanded", "false");
        });
    }

    @Test
    @Tag("CART-07")
    @DisplayName("same line in two containers: page objects never mix them up")
    void sameLineInTwoContainers(ShopPage shopPage, CartPage cartPage, Page page) {
        String id = shopPage.directlyAddableProductIds().getFirst();

        step("open the cart page with the mini-cart on top", () -> {
            shopPage.addToCart(id);
            cartPage.open();
            cartPage.header.miniCart.open();
        });

        step("the line exists twice on the page, each page object sees exactly one", () -> {
            assertThat(page.locator("[data-testid=\"cart-line\"][data-product-id=\"" + id + "\"]"))
                    .hasCount(2);
            assertThat(cartPage.lines).hasCount(1);
            assertThat(cartPage.header.miniCart.lines).hasCount(1);
        });

        step("a change in the mini-cart shows on the cart page", () -> {
            cartPage.header.miniCart.line(id).stepper.increaseButton.click();
            assertThat(cartPage.line(id).stepper.input).hasValue("2");
        });
    }

    @Test
    @Tag("CART-08")
    @DisplayName("\"View cart\" goes to the cart page and closes the panel")
    void viewCart(ShopPage shopPage, Page page) {
        MiniCart miniCart = shopPage.header.miniCart;

        miniCart.open();
        miniCart.viewCartLink.click();
        assertThat(page).hasURL(Pattern.compile("/cart$"));
        assertThat(miniCart.panel).isHidden();
    }
}
