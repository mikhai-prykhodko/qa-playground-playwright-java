package io.github.mikhaiprykhodko.qaplayground.features.locators;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.math.BigDecimal;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Narrowing a set of similar elements: chaining (search inside), filter() by text or by a child
 * locator, and()/or() to combine conditions, nth()/first()/last() for position (position last: it breaks
 * when the order changes).
 */
@UiTest
@DisplayName("Filtering and chaining")
class FiltersAndChainingTest {

    @BeforeEach
    void openShop(ShoppingFlow shopping) {
        shopping.openShop();
    }

    @Test
    @Tag("LOC-08")
    @DisplayName("chaining: search inside a container")
    void chaining(Page page, ShopPage shopPage) {
        String id = shopPage.productIds().getFirst();
        Locator card = page.getByTestId("product-grid").locator("[data-product-id=\"" + id + "\"]");

        assertThat(card.getByRole(com.microsoft.playwright.options.AriaRole.HEADING))
                .hasText(shopPage.card(id).name.innerText());
    }

    @Test
    @Tag("LOC-09")
    @DisplayName("filter({ hasText }) and filter({ hasNotText })")
    void filterByText(ShopPage shopPage) {
        String name =
                shopPage.card(shopPage.productIds().getFirst()).name.innerText().trim();

        step(
                "hasText \"" + name + "\": exactly one card",
                () -> assertThat(shopPage.cards.filter(new Locator.FilterOptions().setHasText(name)))
                        .hasCount(1));

        step(
                "hasNotText: all the others",
                () -> assertThat(shopPage.cards.filter(new Locator.FilterOptions().setHasNotText(name)))
                        .hasCount(shopPage.cards.count() - 1));
    }

    @Test
    @Tag("LOC-10")
    @DisplayName("filter({ has }) and filter({ hasNot }): cards by what they contain")
    void filterByChild(ShopPage shopPage, Page page) {
        Locator saleBadge = page.locator("[data-badge=\"sale\"]");
        Locator onSale = shopPage.cards.filter(new Locator.FilterOptions().setHas(saleBadge));
        Locator notOnSale = shopPage.cards.filter(new Locator.FilterOptions().setHasNot(saleBadge));

        step(
                "has + hasNot split the cards into two complete groups",
                () -> Assertions.assertThat(onSale.count() + notOnSale.count()).isEqualTo(shopPage.cards.count()));

        step("every sale card shows a struck-through regular price", () -> {
            for (Locator card : onSale.all()) {
                assertThat(card.locator("s")).isVisible();
            }
        });
    }

    @Test
    @Tag("LOC-11")
    @DisplayName("and(): both conditions on the same element")
    void and(ShopPage shopPage, Page page) {
        // a button that is BOTH "add to cart" AND enabled
        Locator enabledAdd = page.getByTestId("add-to-cart").and(page.locator(":enabled"));

        assertThat(enabledAdd).hasCount(shopPage.directlyAddableProductIds().size());
    }

    @Test
    @Tag("LOC-12")
    @DisplayName("or(): whichever appears — grid or empty state")
    void or(ShopPage shopPage) {
        shopPage.filters.priceMin.fill("999999");

        step("grid.or(empty) matches whichever is shown — here the empty state", () -> {
            assertThat(shopPage.grid.or(shopPage.empty)).isVisible();
            assertThat(shopPage.empty).isVisible();
        });
    }

    @Test
    @Tag("LOC-13")
    @DisplayName("nth(), first(), last() — position, when order is the point of the test")
    void position(ShopPage shopPage) {
        shopPage.sortSelect.selectOption("price-asc");

        step("sorted by price: first() ≤ nth(1) ≤ last()", () -> {
            BigDecimal first = amount(shopPage.cards.first());
            BigDecimal second = amount(shopPage.cards.nth(1));
            BigDecimal last = amount(shopPage.cards.last());

            Assertions.assertThat(first).isLessThanOrEqualTo(second);
            Assertions.assertThat(second).isLessThanOrEqualTo(last);
        });
    }

    private static BigDecimal amount(Locator card) {
        return Money.parse(card.getByTestId("product-price").getAttribute("data-amount"));
    }
}
