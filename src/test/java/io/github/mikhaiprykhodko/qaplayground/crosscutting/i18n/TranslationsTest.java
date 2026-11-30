package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.HomePage;
import java.util.List;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@UiTest
@Tag("i18n")
@Tag("market")
@DisplayName("Translations")
class TranslationsTest {

    private static final List<String> PAGES =
            List.of("", "login", "forms", "dynamic", "tables", "frames", "dialogs", "shop", "cart");
    /** e.g. "forms.title" — a translation key shown instead of its text. */
    private static final Pattern RAW_KEY = Pattern.compile(
            "\\b(nav|forms|tables|dialogs|shop|cart|checkout|error|product|spec|color|review|badge|category|minicart|search|footer|info)\\.[a-z]+\\b");
    /** e.g. "{count}" — a placeholder that was not filled in. */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\w+}");

    @Test
    @Tag("I18N-13")
    @DisplayName("no page shows raw keys or unresolved placeholders")
    void noRawKeys(Page page, MarketContext ctx) {
        for (String path : PAGES) {
            step(
                    "/" + (path.isEmpty() ? "home" : path) + ": no \"forms.title\" keys, no \"{count}\" placeholders",
                    () -> {
                        page.navigate(ctx.urlPrefix() + (path.isEmpty() ? "" : "/" + path));
                        assertThat(page.getByTestId("page-title")).isVisible();
                        String text = page.locator("main").innerText();

                        Assertions.assertThat(text).as("page /" + path).doesNotContainPattern(RAW_KEY);
                        Assertions.assertThat(text).as("page /" + path).doesNotContainPattern(PLACEHOLDER);
                    });
        }
    }

    @Test
    @Tag("I18N-14")
    @DisplayName("every language of the market is selectable")
    void everyLanguageSelectable(HomePage homePage, Page page, MarketContext ctx) {
        assumeTrue(ctx.market().languages().size() > 1, ctx.market() + " has a single language");
        homePage.open();

        for (Lang lang : ctx.market().languages()) {
            step(lang + ": the page language and URL follow", () -> {
                homePage.header.switchLanguage(lang);
                assertThat(page.locator("html")).hasAttribute("lang", lang.code());
                assertThat(page).hasURL(Pattern.compile("/" + ctx.market().code() + "/" + lang.code() + "$"));
            });
        }
    }
}
