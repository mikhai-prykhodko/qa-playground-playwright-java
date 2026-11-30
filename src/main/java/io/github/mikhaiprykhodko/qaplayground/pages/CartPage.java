package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.components.CartLine;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;

public final class CartPage extends BasePage {

    /**
     * The header mini-cart renders the same list and lines (same test ids). Scoping by the {@code <main>}
     * landmark keeps this page object on the cart page's own list.
     */
    public final Locator list = page.getByRole(AriaRole.MAIN).getByTestId("cart-lines");

    public final Locator lines = list.getByTestId("cart-line");
    public final Locator empty = page.getByTestId("cart-empty");
    public final Locator summary = page.getByTestId("cart-summary");
    public final Locator subtotal = summary.getByTestId("summary-subtotal");
    public final Locator vat = summary.getByTestId("summary-vat");
    public final Locator shipping = summary.getByTestId("summary-shipping");
    public final Locator total = summary.getByTestId("summary-total");
    public final Locator freeShippingHint = summary.getByTestId("free-shipping-hint");
    public final Locator checkoutButton = summary.getByTestId("checkout-button");

    public CartPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "cart";
    }

    public CartLine line(String productId) {
        return new CartLine(list.locator("[data-testid=\"cart-line\"][data-product-id=\"" + productId + "\"]"));
    }

    /** The data-amount of a summary field (subtotal, vat, shipping, total). */
    public BigDecimal amount(Locator field) {
        return Money.parse(field.getAttribute("data-amount"));
    }
}
