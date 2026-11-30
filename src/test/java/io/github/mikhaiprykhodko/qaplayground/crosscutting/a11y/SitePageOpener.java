package io.github.mikhaiprykhodko.qaplayground.crosscutting.a11y;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;

/** Opens a page of {@link io.github.mikhaiprykhodko.qaplayground.data.SitePages} and waits until it is fully rendered. */
final class SitePageOpener {

    private SitePageOpener() {}

    static void open(String path, Page page, MarketContext ctx) {
        if ("product".equals(path)) {
            // the product page is found by discovery: the first product of the live shop
            ShopPage shopPage = new ShopPage(page, ctx);

            shopPage.open();
            shopPage.waitForProducts();
            shopPage.card(shopPage.productIds().getFirst()).open();
        } else {
            page.navigate(ctx.urlPrefix() + ("home".equals(path) ? "" : "/" + path));
        }

        assertThat(page.getByTestId("page-title")).isVisible();
        assertThat(page.locator("[aria-busy=\"true\"]")).hasCount(0);
    }
}
