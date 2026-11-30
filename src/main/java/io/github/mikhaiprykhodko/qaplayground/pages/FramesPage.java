package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.FrameLocator;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;

public final class FramesPage extends BasePage {

    /** frameLocator: elements inside the iframe are resolved lazily and auto-waited. */
    public final FrameLocator simpleFrame = page.frameLocator("[data-testid=\"simple-frame\"]");

    public final FrameLocator outerFrame = page.frameLocator("[data-testid=\"outer-frame\"]");
    public final FrameLocator innerFrame = outerFrame.frameLocator("#inner-frame");

    /** Playwright CSS and test-id locators pierce open shadow roots automatically. */
    public final Locator shadowCounter = page.getByTestId("shadow-counter");

    public final Locator shadowIncrement = shadowCounter.getByTestId("shadow-increment");
    public final Locator shadowDecrement = shadowCounter.getByTestId("shadow-decrement");
    public final Locator shadowCount = shadowCounter.getByTestId("shadow-count");
    public final Locator shadowUserCard = page.getByTestId("shadow-user-card");

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public FramesPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "frames";
    }
}
