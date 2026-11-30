package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;

/** The start page: market info and cards linking to the playground pages. */
public final class HomePage extends BasePage {

    public final Locator marketInfo = page.getByTestId("market-info");

    /** A card linking to a playground page: forms, dynamic, tables, frames, dialogs, shop. */
    public Locator card(String name) {
        return page.getByTestId("card-" + name);
    }

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public HomePage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "";
    }
}
