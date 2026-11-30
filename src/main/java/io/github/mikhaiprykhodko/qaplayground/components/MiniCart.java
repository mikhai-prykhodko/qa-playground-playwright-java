package io.github.mikhaiprykhodko.qaplayground.components;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import io.qameta.allure.Step;

/** Header mini-cart: toggle button + dropdown panel. Root: {@code [data-testid="mini-cart-widget"]}. */
public final class MiniCart extends BaseComponent {

    public final Locator toggle = root.getByTestId("mini-cart-toggle");
    public final Locator count = root.getByTestId("cart-count");
    public final Locator panel = root.getByTestId("mini-cart");
    public final Locator lines = panel.getByTestId("cart-line");
    public final Locator subtotal = panel.getByTestId("mini-cart-subtotal");
    public final Locator empty = panel.getByTestId("mini-cart-empty");
    public final Locator viewCartLink = panel.getByTestId("mini-cart-view-cart");
    public final Locator closeButton = panel.getByTestId("mini-cart-close");

    public MiniCart(Locator root) {
        super(root);
    }

    /** A line by product id; scoped to the panel, so it never matches the cart page's own lines. */
    public CartLine line(String productId) {
        return new CartLine(panel.locator("[data-testid=\"cart-line\"][data-product-id=\"" + productId + "\"]"));
    }

    @Step("Open the mini-cart")
    public void open() {
        if (!"true".equals(toggle.getAttribute("aria-expanded"))) {
            toggle.click();
        }

        assertThat(panel).isVisible();
    }

    @Step("Close the mini-cart")
    public void close() {
        closeButton.click();
        assertThat(panel).isHidden();
    }
}
