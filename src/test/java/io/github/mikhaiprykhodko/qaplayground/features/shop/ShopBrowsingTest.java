package io.github.mikhaiprykhodko.qaplayground.features.shop;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.FacetGroup;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@UiTest
@DisplayName("Shop filters, sorting and views")
class ShopBrowsingTest {

    @BeforeEach
    void openShop(ShopPage shopPage) {
        shopPage.open();
        shopPage.waitForProducts();
    }

    @Test
    @Tag("SHOP-01")
    @Tag("market")
    @DisplayName("result count matches the cards shown")
    void resultCountMatchesCards(ShopPage shopPage) {
        assertThat(shopPage.resultCount).hasAttribute("data-count", String.valueOf(shopPage.cards.count()));
    }

    @Test
    @Tag("SHOP-02")
    @Tag("market")
    @DisplayName("category filter: result count equals the facet count")
    void categoryFilter(ShopPage shopPage, Page page) {
        FacetGroup category = shopPage.filters.category;
        // discover a category that has products in this market
        String chosen = category.values().stream()
                .filter(c -> category.count(c) > 0)
                .findFirst()
                .orElseThrow(() -> new AssertionError("at least one non-empty category"));
        int expected = category.count(chosen);

        step("filter by \"" + chosen + "\": " + expected + " products, filter in the URL", () -> {
            category.checkbox(chosen).check();
            assertThat(page).hasURL(Pattern.compile("category=" + chosen));
            assertThat(shopPage.cards).hasCount(expected);
        });
    }

    @Test
    @Tag("SHOP-03")
    @Tag("market")
    @DisplayName("\"in stock only\" hides sold-out products")
    void inStockOnly(ShopPage shopPage) {
        int total = shopPage.cards.count();
        int soldOut = shopPage.outOfStockProductIds().size();

        step("\"in stock only\": " + total + " − " + soldOut + " sold out = " + (total - soldOut) + " products", () -> {
            shopPage.filters.availability.checkbox("in-stock").check();
            assertThat(shopPage.cards).hasCount(total - soldOut);
            assertThat(shopPage.grid.locator("[data-stock=\"out\"]")).hasCount(0);
        });
    }

    @Test
    @Tag("SHOP-04")
    @DisplayName("price range keeps only prices inside it")
    void priceRange(ShopPage shopPage) {
        List<BigDecimal> prices = shopPage.prices().stream().sorted().toList();
        BigDecimal min = prices.get(prices.size() / 4);
        BigDecimal max = prices.get(prices.size() * 3 / 4);
        long inside = prices.stream()
                .filter(p -> p.compareTo(min) >= 0 && p.compareTo(max) <= 0)
                .count();

        step("set the price range " + min + "–" + max, () -> {
            shopPage.filters.priceMin.fill(min.toPlainString());
            shopPage.filters.priceMax.fill(max.toPlainString());
            assertThat(shopPage.cards).hasCount((int) inside);
        });

        step(
                "every price shown is inside the range",
                () -> Assertions.assertThat(shopPage.prices())
                        .allSatisfy(p -> Assertions.assertThat(p).isBetween(min, max)));
    }

    @ParameterizedTest(name = "sorting by price, {0}")
    @ValueSource(strings = {"price-asc", "price-desc"})
    @Tag("SHOP-05")
    @DisplayName("sorting by price")
    void sortingByPrice(String sort, ShopPage shopPage) {
        step("choose \"" + sort + "\"", () -> {
            shopPage.sortSelect.selectOption(sort);
            assertThat(shopPage.sortSelect).hasValue(sort);
        });

        Comparator<BigDecimal> order = "price-asc".equals(sort) ? Comparator.naturalOrder() : Comparator.reverseOrder();

        step(
                "prices are in " + ("price-asc".equals(sort) ? "ascending" : "descending") + " order",
                () -> Assertions.assertThat(shopPage.prices()).isSortedAccordingTo(order));
    }

    @Test
    @Tag("SHOP-06")
    @Tag("market")
    @DisplayName("sorting by name follows the language collation")
    void sortingByName(ShopPage shopPage, MarketContext ctx) {
        shopPage.sortSelect.selectOption("name");
        Locator names = shopPage.cards.getByTestId("product-name");
        Collator collator = Collator.getInstance(ctx.locale());
        List<String> sorted = names.allTextContents().stream().sorted(collator).toList();

        assertThat(names).hasText(sorted.toArray(String[]::new));
    }

    @Test
    @Tag("SHOP-07")
    @DisplayName("switches between grid and list view")
    void gridAndListView(ShopPage shopPage) {
        step("the grid view is the default", () -> assertThat(shopPage.grid).hasAttribute("data-view", "grid"));

        step("\"list\" switches the view and the pressed button", () -> {
            shopPage.listViewButton.click();
            assertThat(shopPage.grid).hasAttribute("data-view", "list");
            assertThat(shopPage.listViewButton).hasAttribute("aria-pressed", "true");
            assertThat(shopPage.gridViewButton).hasAttribute("aria-pressed", "false");
        });
    }

    @Test
    @Tag("SHOP-08")
    @DisplayName("impossible filters show an empty state, \"clear\" restores everything")
    void emptyStateAndClear(ShopPage shopPage) {
        int total = shopPage.cards.count();

        step("a minimum price of 999999 shows the empty state", () -> {
            shopPage.filters.priceMin.fill("999999");
            assertThat(shopPage.empty).isVisible();
        });

        step("\"clear\" brings back all " + total + " products", () -> {
            shopPage.filters.clearButton.click();
            assertThat(shopPage.cards).hasCount(total);
        });
    }

    @Test
    @Tag("SHOP-09")
    @DisplayName("filters live in the URL: a deep link restores them")
    void deepLinkRestoresFilters(ShopPage shopPage, Page page) {
        record State(String url, List<String> ids) {}

        State state = step("set a filter, a sort order and the list view", () -> {
            shopPage.filters.availability.checkbox("in-stock").check();
            shopPage.sortSelect.selectOption("price-desc");
            shopPage.listViewButton.click();

            return new State(page.url(), shopPage.productIds());
        });

        step("opening the same URL fresh restores all three and the same products", () -> {
            page.navigate(state.url());
            shopPage.waitForProducts();
            assertThat(shopPage.filters.availability.checkbox("in-stock")).isChecked();
            assertThat(shopPage.sortSelect).hasValue("price-desc");
            assertThat(shopPage.grid).hasAttribute("data-view", "list");
            Assertions.assertThat(shopPage.productIds()).isEqualTo(state.ids());
        });
    }

    @Test
    @Tag("SHOP-10")
    @DisplayName("facet groups can be collapsed")
    void facetGroupsCollapse(ShopPage shopPage) {
        FacetGroup group = shopPage.filters.category;

        step(
                "the category group is expanded by default",
                () -> Assertions.assertThat(group.isExpanded()).isTrue());

        step("clicking its title collapses it", () -> {
            group.title.click();
            Assertions.assertThat(group.isExpanded()).isFalse();
            assertThat(group.options.first()).isHidden();
        });
    }
}
