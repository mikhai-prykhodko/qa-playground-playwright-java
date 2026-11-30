package io.github.mikhaiprykhodko.qaplayground.flows;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Address;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.qameta.allure.Step;
import java.util.regex.Pattern;

/** From the cart to the order confirmation. */
public final class CheckoutFlow extends BaseFlow {

    public record PlacedOrder(String orderNumber, String payment) {}

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public CheckoutFlow(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    /** Clicks "checkout" on the cart page; anonymous users end up on the login page. */
    @Step("Start checkout from the cart")
    public void startFromCart() {
        cartPage.checkoutButton.click();
    }

    /** On the login page reached via the checkout redirect: log in and land back on checkout. */
    @Step("Log in as {user} when asked")
    public void loginWhenAsked(User user) {
        assertThat(page).hasURL(Pattern.compile("/login\\?redirect="));
        loginPage.login(user.username(), user.password());
        assertThat(page).hasURL(Pattern.compile("/checkout$"));
    }

    /** Fills the market's address, pays with the market's last payment method and places the order. */
    public PlacedOrder placeOrder() {
        return placeOrder(Address.of(ctx.market()), ctx.market().payments().getLast());
    }

    @Step("Place the order")
    public PlacedOrder placeOrder(Address address, String payment) {
        checkoutPage.placeOrder(address, payment);
        assertThat(checkoutPage.confirmation).containsText(ctx.texts().checkoutSuccess());

        return new PlacedOrder(checkoutPage.orderNumber.innerText().trim(), payment);
    }
}
