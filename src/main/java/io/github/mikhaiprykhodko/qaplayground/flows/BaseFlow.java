package io.github.mikhaiprykhodko.qaplayground.flows;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;

/**
 * Flows are the layer above page objects: business steps ("add any product in stock", "complete
 * checkout") composed from several pages. Journeys read as flows; feature tests use page objects
 * directly. Inject a flow like a page object: {@code void test(ShoppingFlow shopping)}.
 */
public abstract class BaseFlow {

    protected final Page page;
    protected final MarketContext ctx;

    protected final LoginPage loginPage;
    protected final ShopPage shopPage;
    protected final ProductPage productPage;
    protected final CartPage cartPage;
    protected final CheckoutPage checkoutPage;

    protected BaseFlow(Page page, MarketContext ctx) {
        this.page = page;
        this.ctx = ctx;
        this.loginPage = new LoginPage(page, ctx);
        this.shopPage = new ShopPage(page, ctx);
        this.productPage = new ProductPage(page, ctx);
        this.cartPage = new CartPage(page, ctx);
        this.checkoutPage = new CheckoutPage(page, ctx);
    }
}
