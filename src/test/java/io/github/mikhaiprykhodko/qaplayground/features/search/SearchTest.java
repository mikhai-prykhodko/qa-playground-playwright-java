package io.github.mikhaiprykhodko.qaplayground.features.search;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.components.SearchBox;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Header search (ARIA combobox, no test ids). The search term is DISCOVERED from a product name in the
 * live shop, so the tests don't depend on the catalog.
 */
@UiTest
@DisplayName("Header search")
class SearchTest {

    private String productId;
    private String productName;

    @BeforeEach
    void discoverAProduct(ShoppingFlow shopping, ShopPage shopPage) {
        shopping.openShop();
        productId = shopPage.productIds().getFirst();
        productName = shopPage.card(productId).name.innerText().trim();
    }

    private String term() {
        return productName.substring(0, 4);
    }

    @Test
    @Tag("SRCH-01")
    @Tag("market")
    @DisplayName("typing part of a name suggests the product")
    void suggestsTheProduct(ShopPage shopPage) {
        SearchBox search = shopPage.header.search;

        search.type(term());
        assertThat(search.input).hasAttribute("aria-expanded", "true");
        assertThat(search.option(productName)).isVisible();
    }

    @Test
    @Tag("SRCH-02")
    @DisplayName("a suggestion opens the product page")
    void suggestionOpensTheProduct(ShopPage shopPage, ProductPage productPage, Page page) {
        SearchBox search = shopPage.header.search;

        step("pick \"" + productName + "\" from the suggestions", () -> {
            search.type(term());
            search.option(productName).click();
        });

        step("its product page opens, the search box is cleared", () -> {
            assertThat(page).hasURL(Pattern.compile("/shop/" + productId + "$"));
            assertThat(productPage.title).hasText(productName);
            assertThat(search.input).hasValue("");
        });
    }

    @Test
    @Tag("SRCH-03")
    @DisplayName("keyboard: ArrowDown marks a suggestion active, Enter opens it")
    void keyboard(ShopPage shopPage, Page page) {
        SearchBox search = shopPage.header.search;

        search.type(term());
        assertThat(search.options.first()).isVisible();

        step("ArrowDown marks the first suggestion active", () -> {
            search.input.press("ArrowDown");
            assertThat(search.options.first()).hasAttribute("aria-selected", "true");
            assertThat(search.input).hasAttribute("aria-activedescendant", Pattern.compile(".+"));
        });

        step("Enter opens it", () -> {
            search.input.press("Enter");
            assertThat(page).hasURL(Pattern.compile("/shop/p-"));
        });
    }

    @Test
    @Tag("SRCH-04")
    @DisplayName("Enter without a suggestion shows the filtered shop, with a way to clear it")
    void enterFiltersTheShop(ShopPage shopPage, Page page) {
        String term = term();

        shopPage.header.search.submit(term);

        step("the shop shows only products containing \"" + term + "\"", () -> {
            assertThat(page).hasURL(Pattern.compile("\\?q=.+"));
            Assertions.assertThat(URLDecoder.decode(page.url().replaceFirst(".*\\?q=", ""), StandardCharsets.UTF_8))
                    .isEqualTo(term);
            List<String> names = shopPage.cards.getByTestId("product-name").allInnerTexts();

            Assertions.assertThat(names)
                    .isNotEmpty()
                    .allSatisfy(n ->
                            Assertions.assertThat(n.toLowerCase(Locale.ROOT)).contains(term.toLowerCase(Locale.ROOT)));
        });

        step("\"Clear search\" removes the term", () -> {
            page.getByRole(AriaRole.STATUS).getByRole(AriaRole.BUTTON).click();
            assertThat(page).not().hasURL(Pattern.compile("\\?q="));
        });
    }

    @Test
    @Tag("SRCH-05")
    @DisplayName("a term with no match says so")
    void noMatch(ShopPage shopPage) {
        SearchBox search = shopPage.header.search;

        search.type("zzqx");
        assertThat(search.suggestions).containsText("zzqx");
        assertThat(search.options).hasCount(0);
    }

    @Test
    @Tag("SRCH-06")
    @DisplayName("Escape closes the suggestions")
    void escapeCloses(ShopPage shopPage) {
        SearchBox search = shopPage.header.search;

        step("typing opens the suggestions", () -> {
            search.type(term());
            assertThat(search.suggestions).isVisible();
        });

        step("Escape closes them", () -> {
            search.input.press("Escape");
            assertThat(search.suggestions).isHidden();
        });
    }
}
