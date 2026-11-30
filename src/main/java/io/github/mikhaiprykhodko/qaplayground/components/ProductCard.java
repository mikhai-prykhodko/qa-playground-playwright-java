package io.github.mikhaiprykhodko.qaplayground.components;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import io.qameta.allure.Step;
import java.math.BigDecimal;
import java.util.Locale;

/**
 * A product card. The same component appears in the shop grid and in "You may also like" on product
 * pages — always create it from a scoped locator.
 */
public final class ProductCard extends BaseComponent {

    public enum Stock {
        IN,
        LOW,
        OUT;

        static Stock of(String value) {
            return valueOf(value.toUpperCase(Locale.ROOT));
        }
    }

    /** Everything a card shows, read in one go: the expected values for later steps. */
    public record Details(String id, String name, BigDecimal price, String currency, Stock stock) {}

    public final Locator link = root.getByTestId("product-link");
    public final Locator name = root.getByTestId("product-name");
    public final Locator price = root.getByTestId("product-price");
    public final Locator regularPrice = root.getByTestId("product-regular-price");
    /** Present for products without options. */
    public final Locator addButton = root.getByTestId("add-to-cart");
    /** Present instead of addButton for products with sizes/colours. */
    public final Locator chooseOptionsLink = root.getByTestId("choose-options");

    public ProductCard(Locator root) {
        super(root);
    }

    /** "new" or "sale". */
    public Locator badge(String kind) {
        return root.locator("[data-testid=\"product-badge\"][data-badge=\"" + kind + "\"]");
    }

    public BigDecimal priceAmount() {
        return Money.parse(price.getAttribute("data-amount"));
    }

    public Details read() {
        String text = name.textContent();

        return new Details(
                requireNonNull(root.getAttribute("data-product-id"), "data-product-id"),
                text == null ? "" : text.trim(),
                priceAmount(),
                requireNonNull(price.getAttribute("data-currency"), "data-currency"),
                Stock.of(requireNonNull(root.getAttribute("data-stock"), "data-stock")));
    }

    @Step("Open the product from its card")
    public void open() {
        link.click();
    }
}
