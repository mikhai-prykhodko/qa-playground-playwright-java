package io.github.mikhaiprykhodko.qaplayground.pages;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.Address;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Step;
import java.util.List;

public final class CheckoutPage extends BasePage {

    public final Locator fullName = page.getByTestId("checkout-fullName");
    public final Locator street = page.getByTestId("checkout-street");
    public final Locator postal = page.getByTestId("checkout-postal");
    public final Locator city = page.getByTestId("checkout-city");
    public final Locator paymentOptions = page.getByTestId("payment-methods").getByRole(AriaRole.RADIO);
    public final Locator total = page.getByTestId("checkout-total");
    public final Locator placeOrderButton = page.getByTestId("place-order");
    public final Locator confirmation = page.getByTestId("order-confirmation");
    public final Locator orderNumber = page.getByTestId("order-number");

    public CheckoutPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "checkout";
    }

    public Locator payment(String method) {
        return page.getByTestId("payment-" + method);
    }

    public Locator error(String field) {
        return page.getByTestId("checkout-error-" + field);
    }

    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON
    @Step("Read the offered payment methods")
    public List<String> paymentMethods() {
        return (List<String>) requireNonNull(paymentOptions.evaluateAll("inputs => inputs.map(i => i.value)"));
    }

    @Step("Fill in the address ({address.city})")
    public void fillAddress(Address address) {
        address.fullName().ifPresent(fullName::fill);
        street.fill(address.street());
        postal.fill(address.postal());
        city.fill(address.city());
    }

    @Step("Place the order, pay with {payment}")
    public void placeOrder(Address address, String payment) {
        fillAddress(address);
        payment(payment).check();
        placeOrderButton.click();
    }
}
