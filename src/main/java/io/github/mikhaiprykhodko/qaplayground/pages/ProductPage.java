package io.github.mikhaiprykhodko.qaplayground.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.components.OptionGroup;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.components.QuantityStepper;
import io.github.mikhaiprykhodko.qaplayground.components.ReviewCard;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import io.qameta.allure.Step;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;

/** {@code /{market}/{lang}/shop/{productId}} — a page made of nested blocks. */
public final class ProductPage extends BasePage {

    public enum Tab {
        DESCRIPTION,
        SPECS,
        REVIEWS;

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The size and colour chosen by {@link #chooseAvailableOptions()}; empty when the product has none. */
    public record Chosen(Optional<String> size, Optional<String> color) {}

    public final Locator root = page.getByTestId("product-page");
    public final Locator notFound = page.getByTestId("product-not-found");

    // Gallery
    public final Locator gallery = page.getByTestId("gallery");
    public final Locator galleryMain = gallery.getByTestId("gallery-main");
    public final Locator galleryThumbs = gallery.getByTestId("gallery-thumb");

    // Buy box (price, stock, options, quantity, add to cart)
    public final Locator buyBox = page.getByTestId("buy-box");
    public final Locator price = buyBox.getByTestId("product-price");
    public final Locator stock = buyBox.getByTestId("product-stock");
    public final OptionGroup sizes =
            new OptionGroup(buyBox.locator("[data-testid=\"option-group\"][data-option=\"size\"]"));
    public final OptionGroup colors =
            new OptionGroup(buyBox.locator("[data-testid=\"option-group\"][data-option=\"color\"]"));
    public final QuantityStepper quantity = new QuantityStepper(buyBox.getByTestId("quantity-stepper"));
    public final Locator addButton = buyBox.getByTestId("add-to-cart");
    public final Locator variantError = buyBox.getByTestId("variant-error");
    public final Locator addedToast = page.getByTestId("added-toast");

    // Tabs
    public final Locator specsTable = page.getByTestId("specs-table");
    public final Locator reviewList = page.getByTestId("review-list");
    /** Top-level reviews only: direct children of the list, not replies nested inside them. */
    public final Locator topLevelReviews = reviewList.locator(":scope > li > [data-testid=\"review-card\"]");

    // Related products: same ProductCard component as the shop grid, different container
    public final Locator related = page.getByTestId("related-products");
    public final Locator relatedCards = related.getByTestId("product-card");

    public ProductPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "shop";
    }

    @Step("Open product {productId}")
    public void openProduct(String productId) {
        page.navigate(url() + "/" + productId);
        assertThat(title).isVisible();
    }

    public BigDecimal priceAmount() {
        return Money.parse(price.getAttribute("data-amount"));
    }

    public Locator tab(Tab tab) {
        return page.getByTestId("tab-" + tab.id());
    }

    public Locator panel(Tab tab) {
        return page.locator("#panel-" + tab.id());
    }

    @Step("Open the {tab} tab")
    public void openTab(Tab tab) {
        tab(tab).click();
        assertThat(tab(tab)).hasAttribute("aria-selected", "true");
    }

    /** Value cell of a specs row, found by its (translated) label — not by position. */
    public Locator spec(String label) {
        return specsTable
                .getByRole(AriaRole.ROW, new Locator.GetByRoleOptions().setName(label))
                .getByRole(AriaRole.CELL);
    }

    public ReviewCard review(int index) {
        return new ReviewCard(topLevelReviews.nth(index));
    }

    public ProductCard relatedCard(int index) {
        return new ProductCard(relatedCards.nth(index));
    }

    /** Chooses the first available size and colour (whichever the product has). */
    @Step("Choose the first available size and colour")
    public Chosen chooseAvailableOptions() {
        // count() doesn't wait: make sure the product (not the loading skeleton) is rendered first
        assertThat(buyBox).isVisible();

        Optional<String> size = sizes.root.count() > 0 ? Optional.of(sizes.chooseFirstAvailable()) : Optional.empty();
        Optional<String> color =
                colors.root.count() > 0 ? Optional.of(colors.chooseFirstAvailable()) : Optional.empty();

        return new Chosen(size, color);
    }
}
