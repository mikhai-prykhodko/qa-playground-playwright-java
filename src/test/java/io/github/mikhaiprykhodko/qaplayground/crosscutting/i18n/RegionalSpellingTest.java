package io.github.mikhaiprykhodko.qaplayground.crosscutting.i18n;

import static io.qameta.allure.Allure.step;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Localization;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.flows.ShoppingFlow;
import io.github.mikhaiprykhodko.qaplayground.junit.LoggedInAs;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.junit.WithoutCookieConsent;
import io.github.mikhaiprykhodko.qaplayground.pages.CheckoutPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ProductPage;
import io.github.mikhaiprykhodko.qaplayground.pages.ShopPage;
import io.github.mikhaiprykhodko.qaplayground.util.UiTexts;
import io.github.mikhaiprykhodko.qaplayground.util.UiTexts.UiText;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Regional German: Switzerland never writes "ß" (Strasse, Grösse), Germany and Austria do (Straße,
 * Größe). One shared German dictionary gets this wrong for somebody. Covers UI texts AND catalog content.
 */
@UiTest
@WithoutCookieConsent // the cookie banner has relevant words
@LoggedInAs(User.STANDARD) // so does the checkout form
@Tag("i18n")
@Tag("market")
@DisplayName("Regional German spelling")
class RegionalSpellingTest {

    @Test
    @Tag("I18N-07")
    @DisplayName("spelling matches the market (ß in DE/AT, ss in CH)")
    void regionalSpelling(
            Page page,
            MarketContext ctx,
            ShoppingFlow shopping,
            ShopPage shopPage,
            ProductPage productPage,
            CheckoutPage checkoutPage) {
        assumeTrue(ctx.lang() == Lang.DE, "Only German has regional spelling variants here");
        List<UiText> texts = new ArrayList<>();

        step("collect texts: cookie banner and forms", () -> {
            page.navigate(ctx.urlPrefix() + "/forms");
            texts.addAll(UiTexts.collect(page, true));
        });

        step("collect texts: every product page (options, colours, descriptions)", () -> {
            shopping.openShop();

            for (String id : shopPage.productIds()) {
                productPage.openProduct(id);
                texts.addAll(UiTexts.collect(page, true));
            }
        });

        step("collect texts: the checkout form", () -> {
            shopping.openShop();
            shopping.addAnyInStockProduct();
            checkoutPage.open();
            texts.addAll(UiTexts.collect(page, true));
        });

        step("collect texts: a native dialog", () -> {
            page.navigate(ctx.urlPrefix() + "/dialogs");
            page.onceDialog(dialog -> {
                texts.add(new UiText(dialog.message(), "dialog", "window.prompt"));
                dialog.dismiss();
            });
            page.getByTestId("prompt-button").click();
        });

        Pattern wrong = ctx.market() == Market.CH ? Localization.ESZETT : Localization.SWISS_SPELLINGS;
        Map<String, UiText> unique = new LinkedHashMap<>();

        texts.stream().filter(t -> wrong.matcher(t.text()).find()).forEach(t -> unique.putIfAbsent(t.text(), t));

        step(
                "no " + (ctx.market() == Market.CH ? "\"ß\"" : "Swiss \"ss\" spelling") + " in " + texts.size()
                        + " texts",
                () -> Assertions.assertThat(unique.values())
                        .as("Wrong regional spelling for " + ctx.market() + ":\n"
                                + UiTexts.describe(List.copyOf(unique.values())))
                        .isEmpty());
    }
}
