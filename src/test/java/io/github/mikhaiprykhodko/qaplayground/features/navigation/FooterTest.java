package io.github.mikhaiprykhodko.qaplayground.features.navigation;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.HomePage;
import java.util.List;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Footer: landmarks and text only. Links are discovered, not hardcoded. */
@UiTest
@DisplayName("Footer")
class FooterTest {

    @BeforeEach
    void openHome(HomePage homePage) {
        homePage.open();
    }

    @Test
    @Tag("NAV-01")
    @Tag("market")
    @DisplayName("every footer link opens a page titled like the link")
    void everyLinkOpensItsPage(HomePage homePage, Page page) {
        List<String> names =
                homePage.footer.links.allInnerTexts().stream().map(String::trim).toList();

        Assertions.assertThat(names).isNotEmpty();

        for (String name : names) {
            step("\"" + name + "\" opens a page titled \"" + name + "\"", () -> {
                homePage.footer.link(name).click();
                assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1)))
                        .hasText(name);
                assertThat(page.getByTestId("not-found")).hasCount(0);
            });
        }
    }

    @Test
    @Tag("NAV-02")
    @DisplayName("link columns are navigation landmarks named by their heading")
    void columnsAreNamedLandmarks(HomePage homePage) {
        int columns = homePage.footer.columns.count();

        Assertions.assertThat(columns).isGreaterThanOrEqualTo(3);

        for (int i = 0; i < columns; i++) {
            String heading = homePage.footer
                    .columns
                    .nth(i)
                    .getByRole(AriaRole.HEADING)
                    .innerText()
                    .trim();

            step(
                    "column \"" + heading + "\" is a navigation landmark with that name",
                    () -> assertThat(homePage.footer.column(
                                    Pattern.compile("^" + heading + "$", Pattern.CASE_INSENSITIVE)))
                            .isVisible());
        }
    }

    @Test
    @Tag("NAV-03")
    @Tag("market")
    @DisplayName("payment badges match the market payment methods")
    void paymentBadges(HomePage homePage, MarketContext ctx) {
        Locator badges = homePage.footer.root.locator(".payment-badge");

        step(
                "one badge per payment method " + ctx.market().payments(),
                () -> assertThat(badges).hasCount(ctx.market().payments().size()));

        for (Locator badge : badges.all()) {
            String label = badge.innerText().trim();

            step(
                    "\"" + label + "\" is found again by its tooltip",
                    () -> assertThat(homePage.footer.paymentBadge(label)).isVisible());
        }
    }

    @Test
    @Tag("NAV-04")
    @DisplayName("copyright and \"back to top\"")
    void copyrightAndBackToTop(HomePage homePage, Page page) {
        step(
                "the copyright is shown",
                () -> assertThat(homePage.footer.copyright).isVisible());

        step("\"back to top\" jumps to #top", () -> {
            homePage.footer.backToTop.click();
            assertThat(page).hasURL(Pattern.compile("#top$"));
        });
    }
}
