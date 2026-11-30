package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.abort;

import io.github.mikhaiprykhodko.qaplayground.components.OptionGroup;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Line logic: a cart line is one product in one variant. Two variants → two lines; the same variant again
 * → the existing line grows.
 */
@UiTest
@Tag("journey")
@DisplayName("Cart lines per variant")
class CartLinesJourneyTest {

    /** A product whose size (or colour) group offers at least two available values. */
    private record Target(String id, boolean sizes, List<String> values) {}

    private Target target;

    @BeforeEach
    void discoverAProductWithTwoVariants(ShoppingFlow shopping, ShopPage shopPage, ProductPage productPage) {
        shopping.openShop();

        for (String id : shopPage.productIdsWithOptions()) {
            productPage.openProduct(id);

            for (boolean sizes : new boolean[] {true, false}) {
                OptionGroup group = sizes ? productPage.sizes : productPage.colors;

                if (group.root.count() == 0) {
                    continue;
                }

                List<String> values = group.values(OptionGroup.Filter.AVAILABLE);

                if (values.size() >= 2) {
                    target = new Target(id, sizes, values);

                    return;
                }
            }
        }

        abort("No product with two available variants right now");
    }

    @Test
    @Tag("E2E-04")
    @DisplayName("variants make separate lines, the same variant merges into one line")
    void variantsMakeSeparateLines(ProductPage productPage, CartPage cartPage) {
        String first = target.values().get(0);
        String second = target.values().get(1);

        step("add variant \"" + first + "\"", () -> addVariant(productPage, first));
        step("add variant \"" + second + "\"", () -> addVariant(productPage, second));
        step("add variant \"" + first + "\" again", () -> addVariant(productPage, first));

        step("two lines: the first variant has quantity 2", () -> {
            cartPage.open();
            assertThat(cartPage.lines).hasCount(2);
            // line ids are "<product>|<size>|<colour>" with raw ids; the visible text is translated ("Gelb")
            assertThat(cartPage.list
                            .locator("[data-testid=\"cart-line\"][data-line-id*=\"|" + first + "\"]")
                            .getByTestId("quantity-input"))
                    .hasValue("2");
            assertThat(cartPage.header.cartCount).hasText("3");
        });
    }

    private void addVariant(ProductPage productPage, String value) {
        OptionGroup group = target.sizes() ? productPage.sizes : productPage.colors;
        OptionGroup other = target.sizes() ? productPage.colors : productPage.sizes;

        productPage.openProduct(target.id());
        group.option(value).click();

        if (other.root.count() > 0) {
            other.chooseFirstAvailable();
        }

        productPage.addButton.click();
        assertThat(productPage.addedToast).isVisible();
    }
}
