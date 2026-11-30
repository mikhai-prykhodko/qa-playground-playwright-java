package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;

/**
 * One cart line. The app renders the same component in the header mini-cart and on the cart page,
 * so it must always be created from a container-scoped locator.
 */
public final class CartLine extends BaseComponent {

    public final Locator variant = root.getByTestId("line-variant");
    public final Locator unitPrice = root.getByTestId("line-unit-price");
    public final Locator removeButton = root.getByTestId("line-remove");
    public final QuantityStepper stepper = new QuantityStepper(root.getByTestId("quantity-stepper"));

    public CartLine(Locator root) {
        super(root);
    }
}
