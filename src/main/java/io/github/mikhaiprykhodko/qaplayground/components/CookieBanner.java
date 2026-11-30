package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;
import io.qameta.allure.Step;

/** The cookie consent banner. Root: {@code [data-testid="cookie-banner"]}. */
public final class CookieBanner extends BaseComponent {

    /** localStorage key the app stores the consent under. */
    public static final String STORAGE_KEY = "qa.cookieConsent";

    public final Locator acceptButton = root.getByTestId("cookie-accept");
    public final Locator rejectButton = root.getByTestId("cookie-reject");

    public CookieBanner(Locator root) {
        super(root);
    }

    @Step("Accept cookies")
    public void accept() {
        acceptButton.click();
    }

    @Step("Reject cookies")
    public void reject() {
        rejectButton.click();
    }
}
