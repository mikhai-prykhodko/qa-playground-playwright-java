package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;
import io.qameta.allure.Step;

/** − [ n ] + control. Root: {@code [data-testid="quantity-stepper"]} in a buy box, mini-cart or cart line. */
public final class QuantityStepper extends BaseComponent {

    public final Locator decreaseButton = root.getByTestId("quantity-decrease");
    public final Locator increaseButton = root.getByTestId("quantity-increase");
    public final Locator input = root.getByTestId("quantity-input");

    public QuantityStepper(Locator root) {
        super(root);
    }

    @Step("Set the quantity to {quantity}")
    public void set(int quantity) {
        input.fill(String.valueOf(quantity));
    }
}
