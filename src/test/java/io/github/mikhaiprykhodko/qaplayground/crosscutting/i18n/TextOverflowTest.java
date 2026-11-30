package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static java.util.Objects.requireNonNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.HomePage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Long translations ("Zwischensumme", "Effacer la recherche") must not overflow controls, and must not
 * break layouts.
 */
@UiTest
@Tag("i18n")
@Tag("market")
@DisplayName("Text expansion")
class TextOverflowTest {

    private static final String CONTROLS =
            "button, .btn, [role=\"tab\"], .chip, .badge-chip, .nav__link, .payment-badge, th";

    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON
    private static List<String> overflowing(Page page) {
        return (List<String>) page.locator(CONTROLS).evaluateAll("""
                        els => els
                          .filter(el => el.checkVisibility?.() ?? true)
                          .filter(el => el.scrollWidth > el.clientWidth + 1)
                          .map(el => `${el.tagName.toLowerCase()}.${[...el.classList].join('.')} "${(el.textContent ?? '').trim()}" (${el.scrollWidth}px > ${el.clientWidth}px)`)""");
    }

    @Nested
    @DisplayName("Text fits its controls")
    class Controls {

        @ParameterizedTest(name = "/{0}")
        @ValueSource(strings = {"", "shop", "cart", "forms", "tables"})
        @Tag("I18N-10")
        @DisplayName("pages")
        void page(String path, Page page, MarketContext ctx) {
            page.navigate(ctx.urlPrefix() + (path.isEmpty() ? "" : "/" + path));
            assertThat(page.getByTestId("page-title")).isVisible();
            assertThat(page.locator("[aria-busy=\"true\"]")).hasCount(0);

            List<String> overflow = overflowing(page);

            Assertions.assertThat(overflow).as(String.join("\n", overflow)).isEmpty();
        }

        @Test
        @Tag("I18N-11")
        @DisplayName("product page with pseudo-localized (30% longer) text")
        void pseudoProductPage(Page page, MarketContext ctx, ShoppingFlow shopping, ShopPage shopPage) {
            assumeTrue(
                    ctx.market() == Market.CH && ctx.lang() == Lang.DE, "Pseudo-localization is language independent");
            shopping.openShop();
            String id = shopPage.productIdsWithOptions().getFirst();

            page.navigate(ctx.urlPrefix() + "/shop/" + id + "?pseudo=1");
            assertThat(page.getByTestId("buy-box")).isVisible();

            List<String> overflow = overflowing(page);

            Assertions.assertThat(overflow).as(String.join("\n", overflow)).isEmpty();
        }
    }

    /**
     * Text expansion breaks layouts, not only controls: German labels are ~30% longer than French or
     * English ones. At a common laptop width the header's brand, search and account controls must still
     * sit on one row, in every language.
     */
    @Nested
    @DisplayName("Header layout with long translations")
    class HeaderLayout {

        @Test
        @Tag("I18N-12")
        @DisplayName("brand, search and account controls stay on one row at 1024px")
        void headerOnOneRow(Page page, HomePage homePage) {
            page.setViewportSize(1024, 768);
            homePage.open();

            BoundingBox row = requireNonNull(homePage.header.brand.boundingBox(), "the brand is visible");
            Map<String, Locator> parts = new LinkedHashMap<>();

            parts.put("search", homePage.header.search.root);
            parts.put("market selector", homePage.header.marketSelect);
            parts.put("login link", homePage.header.loginLink);

            List<String> wrapped = new ArrayList<>();

            parts.forEach((name, part) -> {
                BoundingBox box = part.boundingBox();
                double middle = box == null ? -1 : box.y + box.height / 2;

                if (middle < row.y || middle > row.y + row.height) {
                    wrapped.add("%s wrapped to another row (middle at y=%.0f, row is y=%.0f–%.0f)"
                            .formatted(name, middle, row.y, row.y + row.height));
                }
            });

            Assertions.assertThat(wrapped).as(String.join("\n", wrapped)).isEmpty();
        }
    }
}
