package io.github.mikhaiprykhodko.qaplayground.features.checkout;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Address;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow;
import io.github.mikhaiprykhodko.qaplayground.flows.CheckoutFlow.PlacedOrder;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.LoggedInAs;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.CartPage;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@UiTest
@LoggedInAs(User.STANDARD)
@DisplayName("Checkout form")
class CheckoutTest {

    @BeforeEach
    void putAProductInTheCart(ShoppingFlow shopping) {
        shopping.openShop();
        shopping.addAnyInStockProduct();
    }

    @Test
    @Tag("CHK-01")
    @Tag("market")
    @DisplayName("offers only the payment methods of the market")
    void offersOnlyTheMarketPaymentMethods(CheckoutPage checkoutPage, MarketContext ctx) {
        checkoutPage.open();

        step(
                "the payment methods are " + ctx.market().payments(),
                () -> org.assertj.core.api.Assertions.assertThat(checkoutPage.paymentMethods())
                        .isEqualTo(ctx.market().payments()));
    }

    @Test
    @Tag("CHK-02")
    @Tag("market")
    @DisplayName("validates the postal code for the market")
    void validatesThePostalCode(CheckoutPage checkoutPage, MarketContext ctx) {
        String postal = ctx.market().postal().invalid().getFirst();

        step("order with the invalid postal code \"" + postal + "\"", () -> {
            checkoutPage.open();
            checkoutPage.placeOrder(
                    Address.of(ctx.market()).withPostal(postal),
                    ctx.market().payments().getFirst());
        });

        step(
                "the postal code error names the market",
                () -> assertThat(checkoutPage.error("postal"))
                        .hasText(ctx.texts()
                                .forms()
                                .postalError(ctx.texts().marketName().get(ctx.market()))));
    }

    @Test
    @Tag("CHK-03")
    @Tag("market")
    @DisplayName("all fields are required")
    void allFieldsAreRequired(CheckoutPage checkoutPage, MarketContext ctx) {
        step("submit the empty form", () -> {
            checkoutPage.open();
            checkoutPage.fullName.fill("");
            checkoutPage.placeOrderButton.click();
        });

        step("every field shows \"required\", no order is placed", () -> {
            for (String field : List.of("fullName", "street", "postal", "city", "payment")) {
                assertThat(checkoutPage.error(field))
                        .hasText(ctx.texts().forms().required());
            }

            assertThat(checkoutPage.confirmation).hasCount(0);
        });
    }

    @Test
    @Tag("CHK-04")
    @DisplayName("the confirmation sentence states the order number")
    void confirmationStatesTheOrderNumber(CheckoutPage checkoutPage, CheckoutFlow checkout) {
        checkoutPage.open();
        PlacedOrder order = checkout.placeOrder();

        step(
                "the confirmation sentence contains " + order.orderNumber(),
                () ->
                        // the sentence itself (first paragraph of the confirmation) must contain the number
                        assertThat(checkoutPage.confirmation.locator("p").first())
                                .containsText(order.orderNumber()));
    }

    @Test
    @Tag("CHK-05")
    @DisplayName("an empty cart cannot be checked out")
    void emptyCartCannotBeCheckedOut(CartPage cartPage, CheckoutPage checkoutPage, Page page) {
        step("empty the cart", () -> {
            cartPage.open();
            cartPage.lines.first().getByTestId("line-remove").click();
            assertThat(cartPage.empty).isVisible();
        });

        step("opening checkout directly redirects to the cart", () -> {
            page.navigate(checkoutPage.url());
            assertThat(page).hasURL(Pattern.compile("/cart$"));
        });
    }
}
