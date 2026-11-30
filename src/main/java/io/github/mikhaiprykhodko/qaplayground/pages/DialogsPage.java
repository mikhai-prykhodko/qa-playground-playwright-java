package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;

public final class DialogsPage extends BasePage {

    public final Locator alertButton = page.getByTestId("alert-button");
    public final Locator confirmButton = page.getByTestId("confirm-button");
    public final Locator promptButton = page.getByTestId("prompt-button");
    public final Locator result = page.getByTestId("dialog-result");
    public final Locator newTabLink = page.getByTestId("new-tab-link");
    public final Locator popupButton = page.getByTestId("popup-button");
    public final Locator openModalButton = page.getByTestId("open-modal");
    public final Locator modal = page.getByRole(AriaRole.DIALOG);
    public final Locator closeModalButton = page.getByTestId("close-modal");
    public final Locator backdrop = page.getByTestId("modal-backdrop");
    public final Locator tooltipHost = page.getByTestId("tooltip-host");
    public final Locator tooltip = page.getByRole(AriaRole.TOOLTIP);
    public final Locator hoverMenu = page.getByTestId("hover-menu");
    public final Locator menuItems = hoverMenu.getByRole(AriaRole.MENUITEM);
    public final Locator menuResult = page.getByTestId("menu-result");

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public DialogsPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "dialogs";
    }
}
