package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Localization;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.FormsPage;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage.Tab;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.UiTexts;
import io.github.mikhaiprykhodko.qaplayground.util.UiTexts.UiText;
import java.util.List;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Pseudo-localization (?pseudo=1): the app renders every dictionary string as "[!! Wárénkórb~~ !!]". Any
 * user-facing text WITHOUT the brackets bypassed the dictionary, i.e. it is hardcoded and would stay
 * untranslated in every language. Runs in the reference market only: hardcoding is a code problem.
 */
@UiTest
@Tag("i18n")
@DisplayName("Pseudo-localization: no hardcoded UI text")
class PseudoLocalizationTest {

    static Stream<String> pages() {
        return Localization.PAGES.stream();
    }

    private static void openPseudo(Page page, String url) {
        page.navigate(url + (url.contains("?") ? "&" : "?") + "pseudo=1");
        assertThat(page.getByTestId("page-title")).isVisible();
        assertThat(page.locator("[aria-busy=\"true\"]")).hasCount(0);
    }

    private static void assertNoHardcodedText(Page page, String state) {
        List<UiText> hardcoded = UiTexts.collect(page).stream()
                .filter(t -> !UiTexts.isPseudoLocalized(t.text()))
                .toList();

        Assertions.assertThat(hardcoded)
                .as(state + " — hardcoded text (not from the dictionary):\n" + UiTexts.describe(hardcoded))
                .isEmpty();
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("I18N-04")
    @DisplayName("pages")
    void page(String path, Page page, MarketContext ctx) {
        openPseudo(page, ctx.urlPrefix() + (path.isEmpty() ? "" : "/" + path));
        assertNoHardcodedText(page, "/" + path);
    }

    @Test
    @Tag("I18N-05")
    @DisplayName("product page, including tabs and reviews")
    void productPage(Page page, MarketContext ctx, ShopPage shopPage, ProductPage productPage) {
        openPseudo(page, ctx.urlPrefix() + "/shop");
        String id = shopPage.productIds().getFirst();

        openPseudo(page, ctx.urlPrefix() + "/shop/" + id);
        productPage.tab(Tab.SPECS).click();
        productPage.tab(Tab.REVIEWS).click();
        assertNoHardcodedText(page, "product " + id);
    }

    @Test
    @Tag("I18N-06")
    @DisplayName("messages that only appear after an action are translated too")
    void messagesAfterActions(
            Page page, MarketContext ctx, LoginPage loginPage, FormsPage formsPage, ShopPage shopPage) {
        step("login error", () -> {
            openPseudo(page, ctx.urlPrefix() + "/login");
            // in pseudo mode every accessible name is "[!! … !!]", so locators by translated name
            // (loginPage.submit = role + "Anmelden") cannot match — use the language-independent test id
            page.getByTestId("login-submit").click(); // empty → validation error
            assertThat(loginPage.error).isVisible();
            assertNoHardcodedText(page, "login error");
        });

        step("form validation errors", () -> {
            openPseudo(page, ctx.urlPrefix() + "/forms");
            formsPage.submitButton.click(); // required-field errors
            assertNoHardcodedText(page, "form validation errors");
        });

        step("shop empty state", () -> {
            openPseudo(page, ctx.urlPrefix() + "/shop?min=999999");
            assertThat(shopPage.empty).isVisible();
            assertNoHardcodedText(page, "shop empty state");
        });
    }
}
