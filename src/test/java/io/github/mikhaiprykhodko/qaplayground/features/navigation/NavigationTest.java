package io.github.mikhaiprykhodko.qaplayground.features.navigation;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.components.CookieBanner;
import io.github.mikhaiprykhodko.qaplayground.components.Header.NavItem;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.junit.WithoutCookieConsent;
import io.github.mikhaiprykhodko.qaplayground.pages.FormsPage;
import io.github.mikhaiprykhodko.qaplayground.pages.HomePage;
import java.util.List;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Navigation & multi-tenancy")
class NavigationTest {

    @Test
    @Tag("NAV-05")
    @Tag("smoke")
    @Tag("market")
    @DisplayName("home page shows the current market configuration")
    void homeShowsMarketConfiguration(HomePage homePage, Page page, MarketContext ctx) {
        homePage.open();

        assertThat(homePage.marketInfo).containsText(ctx.texts().marketName().get(ctx.market()));
        assertThat(homePage.marketInfo).containsText(ctx.market().currency());
        assertThat(homePage.marketInfo).containsText(ctx.market().vatRate().toPlainString() + "%");
        assertThat(page.locator("html")).hasAttribute("lang", ctx.lang().code());
    }

    @Test
    @Tag("NAV-06")
    @Tag("market")
    @DisplayName("main navigation is translated")
    void navigationIsTranslated(HomePage homePage, MarketContext ctx) {
        homePage.open();

        assertThat(homePage.header.navLink(NavItem.HOME))
                .hasText(ctx.texts().nav().home());
        assertThat(homePage.header.navLink(NavItem.FORMS))
                .hasText(ctx.texts().nav().forms());
        assertThat(homePage.header.navLink(NavItem.TABLES))
                .hasText(ctx.texts().nav().tables());
        assertThat(homePage.header.navLink(NavItem.SHOP))
                .hasText(ctx.texts().nav().shop());
    }

    @Test
    @Tag("NAV-07")
    @Tag("smoke")
    @DisplayName("every page is reachable from the home page")
    void everyPageIsReachable(HomePage homePage, Page page) {
        for (String name : List.of("forms", "dynamic", "tables", "frames", "dialogs", "shop")) {
            step("the \"" + name + "\" card opens /" + name, () -> {
                homePage.open();
                homePage.card(name).click();
                assertThat(page).hasURL(Pattern.compile("/" + name + "$"));
                assertThat(homePage.title).isVisible();
            });
        }
    }

    @Test
    @Tag("NAV-08")
    @DisplayName("switching market keeps the current page and uses the default language")
    void switchingMarketKeepsThePage(FormsPage formsPage, Page page) {
        formsPage.open();
        formsPage.header.switchMarket(Market.UK);

        assertThat(page).hasURL(Pattern.compile("/uk/en/forms$"));
        assertThat(formsPage.phonePrefix).hasText("+44");
    }

    @Test
    @Tag("NAV-09")
    @DisplayName("switching language inside a multilingual market")
    void switchingLanguage(HomePage homePage, Page page) {
        homePage.open();
        homePage.header.switchLanguage(Lang.FR);

        assertThat(page).hasURL(Pattern.compile("/ch/fr$"));
        assertThat(homePage.header.languageButton(Lang.FR)).hasAttribute("aria-pressed", "true");
        assertThat(page.locator("html")).hasAttribute("lang", "fr");
    }

    @Test
    @Tag("NAV-10")
    @DisplayName("a language not offered by the market redirects to its default language")
    void unofferedLanguageRedirects(Page page) {
        page.navigate("de/fr/forms");
        assertThat(page).hasURL(Pattern.compile("/de/de$"));
    }

    @Test
    @Tag("NAV-11")
    @DisplayName("an unknown market shows the 404 page")
    void unknownMarket(Page page) {
        page.navigate("xx/en");
        assertThat(page.getByTestId("not-found")).isVisible();
    }

    @Test
    @Tag("NAV-12")
    @Tag("smoke")
    @DisplayName("root URL redirects to the default market")
    void rootRedirects(Page page) {
        page.navigate("./");
        assertThat(page).hasURL(Pattern.compile("/ch/de$"));
    }

    @Nested
    @WithoutCookieConsent
    @DisplayName("Cookie banner")
    class CookieBannerTests {

        @Test
        @Tag("NAV-13")
        @Tag("market")
        @DisplayName("mentions the market privacy law and disappears after consent")
        void privacyLawAndConsent(HomePage homePage, Page page, MarketContext ctx) {
            step("the banner names " + ctx.market().privacyLaw() + ", in the market language", () -> {
                homePage.open();
                assertThat(homePage.cookieBanner.root).containsText(ctx.market().privacyLaw());
                assertThat(homePage.cookieBanner.acceptButton)
                        .hasText(ctx.texts().cookieAccept());
            });

            step("accepting hides it", () -> {
                homePage.cookieBanner.accept();
                assertThat(homePage.cookieBanner.root).isHidden();
            });

            step("the consent is remembered after a reload", () -> {
                page.reload();
                assertThat(homePage.cookieBanner.root).isHidden();
                Assertions.assertThat(page.evaluate("key => localStorage.getItem(key)", CookieBanner.STORAGE_KEY))
                        .isEqualTo("all");
            });
        }

        @Test
        @Tag("NAV-14")
        @DisplayName("\"only necessary\" choice is remembered")
        void onlyNecessaryIsRemembered(HomePage homePage, Page page) {
            homePage.open();
            homePage.cookieBanner.reject();

            Assertions.assertThat(page.evaluate("key => localStorage.getItem(key)", CookieBanner.STORAGE_KEY))
                    .isEqualTo("necessary");
        }
    }
}
