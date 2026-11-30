package io.github.mikhaiprykhodko.qaplayground.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.FilterPanel;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Step;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The shop knows nothing about the catalog in advance: tests DISCOVER what the live site shows
 * (ids, stock, prices) and then act on it.
 */
public final class ShopPage extends BasePage {

    /** What one card shows, read from the page in a single round trip. */
    private record Summary(String id, String stock, boolean addable, boolean sale, BigDecimal price) {}

    public final FilterPanel filters = new FilterPanel(page.getByTestId("filter-panel"));
    public final Locator toolbar = page.getByTestId("shop-toolbar");
    public final Locator resultCount = toolbar.getByTestId("result-count");
    public final Locator sortSelect = toolbar.getByTestId("sort-select");
    public final Locator gridViewButton = toolbar.getByTestId("view-grid");
    public final Locator listViewButton = toolbar.getByTestId("view-list");
    public final Locator grid = page.getByTestId("product-grid");
    /** Cards of the shop grid only (not "related products" or other containers). */
    public final Locator cards = grid.getByTestId("product-card");

    public final Locator empty = page.getByTestId("products-empty");
    public final Locator loading = page.getByTestId("products-loading");
    public final Locator error = page.getByTestId("products-error");
    public final Locator retry = page.getByTestId("products-retry");

    public ShopPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "shop";
    }

    public ProductCard card(String productId) {
        return new ProductCard(grid.locator("[data-testid=\"product-card\"][data-product-id=\"" + productId + "\"]"));
    }

    @Step("Wait for the products to load")
    public void waitForProducts() {
        assertThat(grid.or(empty)).isVisible();
    }

    // ---------- discovery: read the live page, never assume the catalog ----------

    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON: a list of maps
    private List<Summary> scan() {
        List<Map<String, Object>> raw = (List<Map<String, Object>>) requireNonNull(cards.evaluateAll("""
                cards => cards.map(c => ({
                  id: c.getAttribute('data-product-id') ?? '',
                  stock: c.getAttribute('data-stock') ?? '',
                  addable: !!c.querySelector('[data-testid="add-to-cart"]:not([disabled])'),
                  sale: !!c.querySelector('[data-badge="sale"]'),
                  price: c.querySelector('[data-testid="product-price"]')?.getAttribute('data-amount') ?? '0',
                }))"""));

        return raw.stream()
                .map(m -> new Summary(
                        (String) m.get("id"),
                        (String) m.get("stock"),
                        Boolean.TRUE.equals(m.get("addable")),
                        Boolean.TRUE.equals(m.get("sale")),
                        new BigDecimal((String) m.get("price"))))
                .toList();
    }

    private List<String> ids(Predicate<Summary> filter) {
        return scan().stream().filter(filter).map(Summary::id).toList();
    }

    @Step("Find all products")
    public List<String> productIds() {
        return ids(p -> true);
    }

    /** In stock (including low stock): safe to buy. */
    @Step("Find in-stock products")
    public List<String> inStockProductIds() {
        return ids(p -> !"out".equals(p.stock()));
    }

    @Step("Find sold-out products")
    public List<String> outOfStockProductIds() {
        return ids(p -> "out".equals(p.stock()));
    }

    /** In stock AND addable straight from the card (no size/colour to choose). */
    @Step("Find products that can be added straight from the shop")
    public List<String> directlyAddableProductIds() {
        return ids(Summary::addable);
    }

    /** In stock and needs options chosen on the product page first. */
    @Step("Find products with sizes or colours")
    public List<String> productIdsWithOptions() {
        return ids(p -> !"out".equals(p.stock()) && !p.addable());
    }

    @Step("Find products on sale")
    public List<String> saleProductIds() {
        return ids(Summary::sale);
    }

    @Step("Read the prices")
    public List<BigDecimal> prices() {
        return scan().stream().map(Summary::price).toList();
    }

    @Step("Add {productId} to the cart ×{times}")
    public void addToCart(String productId, int times) {
        for (int i = 0; i < times; i++) {
            card(productId).addButton.click();
        }
    }

    public void addToCart(String productId) {
        addToCart(productId, 1);
    }
}
