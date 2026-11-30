package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Localization;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.util.UiTexts;
import io.github.mikhaiprykhodko.qaplayground.util.UiTexts.UiText;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Untranslated text: render each page in English (uk/en) and in the language under test, and report
 * strings that are IDENTICAL in both — English left over in German, French, Italian. Words that are
 * legitimately the same (brands, "Shop", "Min") are allowlisted in {@link Localization}.
 */
@UiTest
@Tag("i18n")
@Tag("market")
@DisplayName("No English left in translated pages")
class UntranslatedTextTest {

    static Stream<String> pages() {
        return Localization.PAGES.stream();
    }

    private static List<UiText> uiTexts(Page page, String url) {
        page.navigate(url);
        assertThat(page.getByTestId("page-title")).isVisible();
        assertThat(page.locator("[aria-busy=\"true\"]")).hasCount(0);

        return UiTexts.collect(page);
    }

    @ParameterizedTest(name = "/{0}")
    @MethodSource("pages")
    @Tag("I18N-15")
    @DisplayName("pages")
    void page(String path, Page page, BrowserContext context, MarketContext ctx) {
        assumeTrue(ctx.lang() != Lang.EN, "English is the reference language");
        String suffix = path.isEmpty() ? "" : "/" + path;
        List<UiText> translated = uiTexts(page, ctx.urlPrefix() + suffix);

        Page englishPage = context.newPage();
        Set<String> english = uiTexts(englishPage, "uk/en" + suffix).stream()
                .map(UiText::text)
                .collect(Collectors.toSet());

        englishPage.close();

        Set<String> allowed = Localization.SAME_AS_ENGLISH.get(ctx.lang());
        List<UiText> untranslated = translated.stream()
                .filter(t -> english.contains(t.text()) && !allowed.contains(t.text()))
                .toList();

        Assertions.assertThat(untranslated)
                .as("Still in English (" + ctx.lang() + "):\n" + UiTexts.describe(untranslated))
                .isEmpty();
    }
}
