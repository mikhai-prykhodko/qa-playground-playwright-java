package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.MiniCart;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow.AddedProduct;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * A shopper in a multilingual market switches language mid-journey (same cart, re-formatted prices), then
 * visits another market (separate cart) and comes back (original cart intact).
 */
@UiTest
@Tag("journey")
@DisplayName("Switching language and market")
class MarketSwitchingJourneyTest {

    private AddedProduct product;

    @BeforeEach
    void twoItemsInTheCart(ShoppingFlow shopping, MarketContext ctx) {
        assumeTrue(ctx.market().languages().size() > 1, ctx.market() + " has a single language");
        shopping.openShop();
        product = shopping.addAnyInStockProduct(2);
    }

    @Test
    @Tag("E2E-08")
    @DisplayName("switching language keeps the cart; switching market keeps carts apart")
    void switchLanguageAndMarket(ShopPage shopPage, Page page, MarketContext ctx) {
        Lang otherLang = ctx.market().languages().stream()
                .filter(l -> l != ctx.lang())
                .findFirst()
                .orElseThrow();
        Market otherMarket = ctx.market() == Market.DE ? Market.UK : Market.DE;
        MiniCart miniCart = shopPage.header.miniCart;

        step(
                "switch language " + ctx.lang() + " → " + otherLang
                        + ": same cart, prices formatted for the new locale",
                () -> {
                    shopPage.header.switchLanguage(otherLang);
                    assertThat(page)
                            .hasURL(Pattern.compile("/" + ctx.market().code() + "/" + otherLang.code() + "/shop"));
                    assertThat(miniCart.count).hasText("2");
                    miniCart.open();
                    // expected from the BROWSER's own Intl (Safari and Node format fr-CH differently)
                    String expected =
                            shopPage.money(product.price(), ctx.market().locale(otherLang));

                    Assertions.assertThat(Money.normalizeSpaces(
                                    miniCart.line(product.id()).unitPrice.innerText()))
                            .isEqualTo(Money.normalizeSpaces(expected));
                    miniCart.close();
                });

        step("switch market " + ctx.market() + " → " + otherMarket + ": a separate, empty cart", () -> {
            shopPage.header.switchMarket(otherMarket);
            assertThat(page)
                    .hasURL(Pattern.compile("/" + otherMarket.code() + "/"
                            + otherMarket.languages().getFirst().code() + "/shop"));
            assertThat(miniCart.count).hasText("0");
        });

        step("back to " + ctx.market() + ": the original cart is still there", () -> {
            shopPage.header.switchMarket(ctx.market());
            assertThat(miniCart.count).hasText("2");
            miniCart.open();
            assertThat(miniCart.line(product.id()).root).isVisible();
        });
    }
}
