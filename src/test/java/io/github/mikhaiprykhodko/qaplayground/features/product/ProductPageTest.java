package io.github.mikhaiprykhodko.qaplayground.features.product;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.abort;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.components.OptionGroup;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.components.ReviewCard;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage.Tab;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Product detail page: nested blocks (gallery, option groups, tabs, specs table, reviews with replies,
 * related products). Products are discovered from the shop first.
 */
@UiTest
@DisplayName("Product page")
class ProductPageTest {

    @BeforeEach
    void openShop(ShopPage shopPage) {
        shopPage.open();
        shopPage.waitForProducts();
    }

    @Test
    @Tag("PDP-01")
    @Tag("market")
    @DisplayName("requires options to be chosen before adding to the cart")
    void requiresOptions(ShopPage shopPage, ProductPage productPage, MarketContext ctx) {
        List<String> withOptions = shopPage.productIdsWithOptions();

        assumeTrue(!withOptions.isEmpty(), "No product with options in " + ctx.market());
        String id = withOptions.getFirst();

        shopPage.card(id).chooseOptionsLink.click();

        step("adding without options shows an error, nothing is added", () -> {
            productPage.addButton.click();
            assertThat(productPage.variantError).isVisible();
            assertThat(productPage.header.cartCount).hasText("0");
        });

        ProductPage.Chosen chosen = productPage.chooseAvailableOptions();

        step("with options chosen the product is added", () -> {
            productPage.addButton.click();
            assertThat(productPage.variantError).isHidden();
            assertThat(productPage.header.cartCount).hasText("1");
        });

        step("the mini-cart line shows the chosen variant", () -> {
            productPage.header.miniCart.open();
            chosen.size()
                    .ifPresent(size -> assertThat(productPage.header.miniCart.line(id).variant)
                            .containsText(size));
        });
    }

    @Test
    @Tag("PDP-02")
    @DisplayName("unavailable options cannot be selected")
    void unavailableOptions(ShopPage shopPage, ProductPage productPage) {
        // find a product with an unavailable option by visiting the products with options
        for (String id : shopPage.productIdsWithOptions()) {
            productPage.openProduct(id);

            for (OptionGroup group : List.of(productPage.sizes, productPage.colors)) {
                if (group.root.count() == 0) {
                    continue;
                }

                Optional<String> unavailable =
                        group.values(OptionGroup.Filter.UNAVAILABLE).stream().findFirst();

                if (unavailable.isEmpty()) {
                    continue;
                }

                Locator option = group.option(unavailable.get());

                step(
                        "option \"" + unavailable.get() + "\" of " + id + " is disabled",
                        () ->
                                // Playwright treats aria-disabled as disabled: a normal click() would wait forever
                                assertThat(option).isDisabled());

                step("a forced click does not select it", () -> {
                    option.click(new Locator.ClickOptions().setForce(true)); // a forced click must still not select it
                    assertThat(option).hasAttribute("aria-checked", "false");
                });

                return;
            }
        }

        abort("No product currently has an unavailable option");
    }

    @Test
    @Tag("PDP-03")
    @DisplayName("quantity cannot exceed the stock of a low-stock product")
    void quantityCappedAtStock(ShopPage shopPage, ProductPage productPage) {
        Optional<String> lowId = shopPage.inStockProductIds().stream()
                .filter(id -> shopPage.card(id).read().stock() == ProductCard.Stock.LOW)
                .findFirst();

        assumeTrue(lowId.isPresent(), "No low-stock product right now");

        // Integer, not int: step() is generic (<T> T step(…)) and T cannot be a primitive; with an int target
        // IntelliJ reports "int cannot be converted to Integer" (javac accepts both)
        Integer stock = step("open low-stock product " + lowId.get(), () -> {
            productPage.openProduct(lowId.get());
            int left = Integer.parseInt(productPage.stock.innerText().replaceAll("\\D", ""));

            Assertions.assertThat(left).isLessThanOrEqualTo(Market.LOW_STOCK_THRESHOLD);

            return left;
        });

        step("asking for " + (stock + 10) + " is capped at the " + stock + " in stock", () -> {
            productPage.quantity.set(stock + 10);
            assertThat(productPage.quantity.input).hasValue(String.valueOf(stock));
            assertThat(productPage.quantity.increaseButton).isDisabled();
        });
    }

    @Test
    @Tag("PDP-04")
    @DisplayName("tabs follow the ARIA keyboard pattern")
    void tabsKeyboardPattern(ShopPage shopPage, ProductPage productPage, Page page) {
        productPage.openProduct(shopPage.productIds().getFirst());
        assertThat(productPage.panel(Tab.DESCRIPTION)).isVisible();

        step("ArrowRight moves focus and selection to the next tab", () -> {
            productPage.tab(Tab.DESCRIPTION).focus();
            page.keyboard().press("ArrowRight");
            assertThat(productPage.tab(Tab.SPECS)).isFocused();
            assertThat(productPage.tab(Tab.SPECS)).hasAttribute("aria-selected", "true");
            assertThat(productPage.panel(Tab.SPECS)).isVisible();
            assertThat(productPage.panel(Tab.DESCRIPTION)).isHidden(); // still attached, just hidden
        });

        step("End selects the last tab", () -> {
            page.keyboard().press("End");
            assertThat(productPage.tab(Tab.REVIEWS)).hasAttribute("aria-selected", "true");
        });

        step("ArrowRight on the last tab wraps around to the first", () -> {
            page.keyboard().press("ArrowRight");
            assertThat(productPage.tab(Tab.DESCRIPTION)).hasAttribute("aria-selected", "true");
        });
    }

    @Test
    @Tag("PDP-05")
    @Tag("market")
    @DisplayName("specs table: every row has a translated label and a value")
    void specsTable(ShopPage shopPage, ProductPage productPage) {
        productPage.openProduct(shopPage.productIds().getFirst());
        productPage.openTab(Tab.SPECS);

        Locator rows = productPage.specsTable.getByRole(AriaRole.ROW);

        Assertions.assertThat(rows.count()).isPositive();

        for (String label : rows.getByRole(AriaRole.ROWHEADER).allTextContents()) {
            step("\"" + label + "\" has a value", () -> {
                Assertions.assertThat(label).as("no raw translation key").doesNotStartWith("spec.");
                // the value is found by its label, not by position
                assertThat(productPage.spec(label)).not().isEmpty();
            });
        }
    }

    @Test
    @Tag("PDP-06")
    @DisplayName("reviews: count matches the tab, replies are nested inside their review")
    void reviewsAndReplies(ShopPage shopPage, ProductPage productPage) {
        // discover a product that has reviews (rating count > 0 on its card)
        Optional<String> reviewed = shopPage.productIds().stream()
                .filter(id -> {
                    Locator count = shopPage.card(id).root.getByTestId("rating-count");

                    return count.count() > 0
                            && !count.innerText().replaceAll("\\D", "").matches("0*");
                })
                .findFirst();

        assumeTrue(reviewed.isPresent(), "No reviewed product right now");

        productPage.openProduct(reviewed.get());
        productPage.openTab(Tab.REVIEWS);
        int announced =
                Integer.parseInt(productPage.tab(Tab.REVIEWS).innerText().replaceAll("\\D", ""));

        step(
                "the tab announces " + announced + " reviews, the list has as many",
                () -> assertThat(productPage.topLevelReviews).hasCount(announced));

        step("all review cards = reviews + the replies nested inside them", () -> {
            // replies are only reachable through their parent review
            int replies = 0;

            for (int i = 0; i < announced; i++) {
                replies += productPage.review(i).replies.count();
            }

            assertThat(productPage.reviewList.getByTestId("review-card")).hasCount(announced + replies);
        });
    }

    @Test
    @Tag("PDP-07")
    @DisplayName("\"Helpful\" toggles a vote on that review only")
    void helpfulVote(ShopPage shopPage, ProductPage productPage) {
        for (String id : shopPage.productIds()) {
            productPage.openProduct(id);

            if (productPage.reviewList.count() == 0) {
                continue;
            }

            productPage.openTab(Tab.REVIEWS);
            ReviewCard first = productPage.review(0);
            int before = first.helpfulCount();

            step("vote: pressed, " + before + " → " + (before + 1), () -> {
                first.helpfulButton.click();
                assertThat(first.helpfulButton).hasAttribute("aria-pressed", "true");
                assertThat(first.helpfulButton).containsText(String.valueOf(before + 1));
            });

            step("vote again: back to " + before, () -> {
                first.helpfulButton.click();
                assertThat(first.helpfulButton).containsText(String.valueOf(before));
            });

            return;
        }

        abort("No reviewed product right now");
    }

    @Test
    @Tag("PDP-08")
    @Tag("market")
    @DisplayName("related products link to other products")
    void relatedProducts(ShopPage shopPage, ProductPage productPage, Page page) {
        String id = shopPage.productIds().getFirst();

        productPage.openProduct(id);
        assumeTrue(productPage.related.count() > 0, "No related products shown");

        step(
                "the product does not recommend itself",
                () -> Assertions.assertThat(productPage.relatedCards.all())
                        .extracting(card -> card.getAttribute("data-product-id"))
                        .doesNotContain(id));

        ProductCard target = productPage.relatedCard(0);
        ProductCard.Details info = target.read();

        step("the first related card opens " + info.id(), () -> {
            target.open();
            assertThat(page).hasURL(Pattern.compile("/shop/" + info.id() + "$"));
            assertThat(productPage.title).hasText(info.name());
        });
    }

    @Test
    @Tag("PDP-09")
    @DisplayName("gallery thumbnails switch the main image")
    void galleryThumbnails(ShopPage shopPage, ProductPage productPage) {
        productPage.openProduct(shopPage.productIds().getFirst());
        int thumbs = productPage.galleryThumbs.count();

        for (int i = thumbs - 1; i >= 0; i--) {
            int index = i;

            step("thumbnail " + (i + 1) + " of " + thumbs + " becomes the main image", () -> {
                productPage.galleryThumbs.nth(index).click();
                assertThat(productPage.galleryMain).hasAttribute("data-image", String.valueOf(index));
                assertThat(productPage.galleryThumbs.nth(index)).hasAttribute("aria-current", "true");
            });
        }
    }

    @Test
    @Tag("PDP-10")
    @Tag("market")
    @DisplayName("an unknown product shows a not-found state, not a crash")
    void unknownProduct(ProductPage productPage) {
        productPage.openProduct("p-does-not-exist-" + System.currentTimeMillis());
        assertThat(productPage.notFound).isVisible();
        assertThat(productPage.root).hasCount(0);
    }
}
