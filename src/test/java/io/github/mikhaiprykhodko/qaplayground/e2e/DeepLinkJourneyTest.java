package io.github.mikhaiprykhodko.qaplayground.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.CookieBanner;
import io.github.mikhaiprykhodko.qaplayground.components.ProductCard;
import io.github.mikhaiprykhodko.qaplayground.config.AppUnderTest;
import io.github.mikhaiprykhodko.qaplayground.data.Address;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.Money;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Someone shares a product link (chat, newsletter, social media). The recipient opens it in a completely
 * fresh browser — no history, no cart, no session — and buys.
 */
@UiTest
@Tag("journey")
@Tag("market")
@DisplayName("Shared product links")
class DeepLinkJourneyTest {

    @Test
    @Tag("E2E-10")
    @DisplayName("a shared link opens the product in a fresh browser and leads to a purchase")
    void sharedLinkLeadsToPurchase(ShoppingFlow shopping, ShopPage shopPage, Browser browser, MarketContext ctx) {
        // the sender picks a product in the live shop (not always the first one)
        shopping.openShop();
        List<String> ids = shopPage.inStockProductIds();
        ProductCard.Details shared = shopPage.card(ids.getLast()).read();
        String link = ctx.urlPrefix() + "/shop/" + shared.id();

        // the recipient: a brand-new browser context, nothing shared with the sender
        try (BrowserContext recipientContext =
                browser.newContext(new Browser.NewContextOptions().setBaseURL(AppUnderTest.baseUrl()))) {
            recipientContext.addInitScript("localStorage.setItem('" + CookieBanner.STORAGE_KEY + "', 'all')");
            Page recipient = recipientContext.newPage();
            ProductPage productPage = new ProductPage(recipient, ctx);
            CartPage cartPage = new CartPage(recipient, ctx);
            CheckoutPage checkoutPage = new CheckoutPage(recipient, ctx);

            step("open the shared link directly", () -> {
                recipient.navigate(link);
                assertThat(productPage.title).hasText(shared.name());
                assertThat(productPage.price).hasAttribute("data-amount", Money.plain(shared.price()));
                assertThat(productPage.header.cartCount).hasText("0");
            });

            step("add it to the cart", () -> {
                productPage.chooseAvailableOptions();
                productPage.addButton.click();
                assertThat(productPage.header.cartCount).hasText("1");
            });

            step("check out as a registered customer", () -> {
                cartPage.open();
                cartPage.checkoutButton.click();
                new LoginPage(recipient, ctx).login(User.STANDARD.username(), User.STANDARD.password());
                assertThat(recipient).hasURL(Pattern.compile("/checkout$"));
                checkoutPage.placeOrder(
                        Address.of(ctx.market()), ctx.market().payments().getFirst());
                assertThat(checkoutPage.confirmation).containsText(ctx.texts().checkoutSuccess());
            });
        }
    }
}
