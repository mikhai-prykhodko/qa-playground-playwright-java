package io.github.mikhaiprykhodko.qaplayground.flows;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.qameta.allure.Step;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Optional;
import org.opentest4j.TestAbortedException;

/**
 * Shopping steps that work with whatever the live catalog offers. Every method discovers candidates
 * first, so it never picks a sold-out product. When the catalog has nothing suitable, the test is
 * skipped with the reason (a data gap, not a failure).
 */
public final class ShoppingFlow extends BaseFlow {

    /** A product in the cart, with what the customer pays (after discount). */
    public record AddedProduct(
            String id, String name, BigDecimal price, int quantity, Optional<String> size, Optional<String> color) {}

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public ShoppingFlow(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Step("Open the shop")
    public void openShop() {
        shopPage.open();
        shopPage.waitForProducts();
    }

    /** Adds an in-stock product that needs no options, straight from the grid. */
    @Step("Add an in-stock product to the cart ×{quantity}")
    public AddedProduct addAnyInStockProduct(int quantity) {
        String id = shopPage.directlyAddableProductIds().stream()
                .findFirst()
                .orElseThrow(() -> new TestAbortedException("No in-stock product can be added straight from the shop"));
        ProductCard.Details card = shopPage.card(id).read();

        shopPage.addToCart(id, quantity);

        return new AddedProduct(id, card.name(), card.price(), quantity, Optional.empty(), Optional.empty());
    }

    public AddedProduct addAnyInStockProduct() {
        return addAnyInStockProduct(1);
    }

    /** The cheapest directly addable product below a price limit (e.g. the free-shipping threshold). */
    @Step("Add the cheapest product below {limit}")
    public AddedProduct addCheapestProductBelow(BigDecimal limit) {
        ProductCard.Details cheapest = shopPage.directlyAddableProductIds().stream()
                .map(id -> shopPage.card(id).read())
                .filter(card -> card.price().compareTo(limit) < 0)
                .min(Comparator.comparing(ProductCard.Details::price))
                .orElseThrow(() -> new TestAbortedException("No addable product below " + limit));

        shopPage.addToCart(cheapest.id());

        return new AddedProduct(
                cheapest.id(), cheapest.name(), cheapest.price(), 1, Optional.empty(), Optional.empty());
    }

    /**
     * Opens an in-stock product that has sizes or colours, chooses the first available options and adds
     * it. Empty when the catalog has no such product.
     */
    @Step("Add a product with options ×{quantity}")
    public Optional<AddedProduct> addProductWithOptions(int quantity) {
        Optional<String> id = shopPage.productIdsWithOptions().stream().findFirst();

        if (id.isEmpty()) {
            return Optional.empty();
        }

        shopPage.card(id.get()).chooseOptionsLink.click();
        ProductPage.Chosen chosen = productPage.chooseAvailableOptions();

        if (quantity > 1) {
            productPage.quantity.set(quantity);
        }

        String name = productPage.title.innerText().trim();
        BigDecimal price = productPage.priceAmount();

        productPage.addButton.click();
        assertThat(productPage.addedToast).isVisible();

        return Optional.of(new AddedProduct(id.get(), name, price, quantity, chosen.size(), chosen.color()));
    }
}
