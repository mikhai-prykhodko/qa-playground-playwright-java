package io.github.mikhaiprykhodko.qaplayground.features.locators;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.HomePage;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 1st choice: USER-FACING locators — find elements the way a user (or a screen reader) perceives them.
 * They survive refactors of markup and CSS, and they fail when accessibility breaks, which is a feature,
 * not a bug.
 */
@UiTest
@DisplayName("User-facing locators")
class UserFacingLocatorsTest {

    @Test
    @Tag("LOC-18")
    @DisplayName("getByRole: landmarks, headings and links by accessible name")
    void getByRole(HomePage homePage, Page page, MarketContext ctx) {
        homePage.open();

        step("landmarks: banner, main, contentinfo", () -> {
            assertThat(page.getByRole(AriaRole.BANNER)).isVisible(); // <header>
            assertThat(page.getByRole(AriaRole.MAIN)).isVisible(); // <main>
            assertThat(page.getByRole(AriaRole.CONTENTINFO)).isVisible(); // <footer>
        });

        step(
                "the level-1 heading",
                () -> assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1)))
                        .hasText(Pattern.compile("QA Playground")));

        step(
                "a link inside the named main navigation",
                () -> assertThat(page.getByRole(
                                        AriaRole.NAVIGATION,
                                        new Page.GetByRoleOptions()
                                                .setName(ctx.texts().nav().main()))
                                .getByRole(
                                        AriaRole.LINK,
                                        new Locator.GetByRoleOptions()
                                                .setName(ctx.texts().nav().shop())))
                        .isVisible());
    }

    @Test
    @Tag("LOC-19")
    @Tag("market")
    @DisplayName("getByLabel: form fields by their label, in the current language")
    void getByLabel(LoginPage loginPage, Page page, MarketContext ctx) {
        loginPage.open();

        page.getByLabel(ctx.texts().login().username(), new Page.GetByLabelOptions().setExact(true))
                .fill("standard_user");
        assertThat(loginPage.username).hasValue("standard_user"); // the page object uses the same strategy
    }

    @Test
    @Tag("LOC-20")
    @Tag("market")
    @DisplayName("getByPlaceholder: the search box has no visible label")
    void getByPlaceholder(HomePage homePage, Page page, MarketContext ctx) {
        homePage.open();

        page.getByPlaceholder(ctx.texts().searchPlaceholder()).fill("xyz");
        assertThat(homePage.header.search.input).hasValue("xyz");
    }

    @Test
    @Tag("LOC-21")
    @DisplayName("getByText: exact vs substring vs regular expression")
    void getByText(HomePage homePage, Page page) {
        homePage.open();

        step("substring and regular expression", () -> {
            assertThat(page.getByText("© 2026 QA Playground", new Page.GetByTextOptions().setExact(false)))
                    .isVisible();
            assertThat(page.getByText(Pattern.compile("^© \\d{4} QA Playground")))
                    .isVisible();
        });

        step("exact: only elements whose WHOLE text is the brand", () -> {
            // header logo, home h1, the brand inside the copyright…
            assertThat(page.getByText("QA Playground", new Page.GetByTextOptions().setExact(true)))
                    .hasCount(3);
            // …but not the copyright line itself, which merely CONTAINS it
            assertThat(page.getByText(Pattern.compile("^© \\d{4}"))
                            .getByText("QA Playground", new Locator.GetByTextOptions().setExact(true)))
                    .hasCount(1);
        });
    }

    @Test
    @Tag("LOC-22")
    @DisplayName("getByAltText: product images by their alt text")
    void getByAltText(ShoppingFlow shopping, ShopPage shopPage, Page page) {
        shopping.openShop();
        String name = shopPage.card(shopPage.productIds().getFirst()).read().name();
        Locator image = page.getByAltText(name, new Page.GetByAltTextOptions().setExact(true));

        step(
                "the image with alt \"" + name + "\" is shown",
                () -> assertThat(image).isVisible());

        step("it is actually loaded, not a broken image", () -> {
            assertThat(image).hasJSProperty("complete", true);
            Assertions.assertThat((Integer) image.evaluate("img => img.naturalWidth"))
                    .isPositive();
        });
    }

    @Test
    @Tag("LOC-23")
    @Tag("market")
    @DisplayName("getByTitle: tooltip text on card images and footer badges")
    void getByTitle(ShoppingFlow shopping, ShopPage shopPage, Page page, MarketContext ctx) {
        shopping.openShop();
        String name = shopPage.card(shopPage.productIds().getFirst()).read().name();

        step(
                "the card image by its tooltip",
                () -> assertThat(page.getByTitle(name, new Page.GetByTitleOptions().setExact(true)))
                        .isVisible());

        step(
                "one titled footer badge per market payment method",
                () ->
                        // filter(hasNot) looks at DESCENDANTS, not the element itself — so select span[title] directly
                        assertThat(shopPage.footer.root.locator("span[title]"))
                                .hasCount(ctx.market().payments().size()));
    }
}
