package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import java.util.regex.Pattern;

public final class DynamicPage extends BasePage {

    private static final Pattern RANDOM_CARD =
            Pattern.compile("random|zufällig|aléatoire|casual", Pattern.CASE_INSENSITIVE);

    public final Locator startLoading = page.getByTestId("start-loading");
    public final Locator spinner = page.getByTestId("spinner");
    public final Locator loadedText = page.getByTestId("loaded-text");
    public final Locator appearedText = page.getByTestId("appeared-text");
    public final Locator countdownButton = page.getByTestId("countdown-button");
    public final Locator countdownResult = page.getByTestId("countdown-result");
    public final Locator showToast = page.getByTestId("show-toast");
    public final Locator toast = page.getByTestId("toast");
    public final Locator ticker = page.getByTestId("ticker");

    /**
     * This button has a random id and class on each visit and no test id — the only stable hook is its
     * position inside the card with a known heading.
     */
    public final Locator randomIdCard = page.locator("article")
            .filter(new Locator.FilterOptions()
                    .setHas(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(RANDOM_CARD))));

    public final Locator randomIdButton = randomIdCard.getByRole(AriaRole.BUTTON);
    public final Locator randomIdCounter = randomIdCard.locator("p");

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public DynamicPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "dynamic";
    }
}
