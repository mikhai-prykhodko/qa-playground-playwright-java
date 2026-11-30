package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.qameta.allure.Step;

/** The header shared by every page. Root: {@code [data-testid="header"]}. */
public final class Header extends BaseComponent {

    /** Main navigation entries; the value is the test id suffix ({@code nav-forms}). */
    @SuppressWarnings("unused") // the app's whole navigation, not only the entries tests click
    public enum NavItem {
        HOME,
        FORMS,
        DYNAMIC,
        TABLES,
        FRAMES,
        DIALOGS,
        SHOP,
        LEGACY
    }

    public final Locator brand = root.getByTestId("brand");
    public final Locator marketSelect = root.getByTestId("market-select");
    public final MiniCart miniCart = new MiniCart(root.getByTestId("mini-cart-widget"));
    /** No test id: the search is found by its landmark role. */
    public final SearchBox search = new SearchBox(root.getByRole(AriaRole.SEARCH));

    public final Locator cartCount = miniCart.count;
    public final Locator loginLink = root.getByTestId("login-link");
    public final Locator logoutButton = root.getByTestId("logout");
    public final Locator loggedInUser = root.getByTestId("logged-in-user");

    public Header(Locator root) {
        super(root);
    }

    public Locator navLink(NavItem item) {
        return root.getByTestId("nav-" + item.name().toLowerCase(java.util.Locale.ROOT));
    }

    public Locator languageButton(Lang lang) {
        return root.getByTestId("lang-" + lang.code());
    }

    @Step("Switch market to {market}")
    public void switchMarket(Market market) {
        marketSelect.selectOption(market.code());
    }

    @Step("Switch language to {lang}")
    public void switchLanguage(Lang lang) {
        languageButton(lang).click();
    }

    @Step("Log out")
    public void logout() {
        logoutButton.click();
    }
}
