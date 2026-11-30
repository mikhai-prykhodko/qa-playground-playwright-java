package io.github.mikhaiprykhodko.qaplayground.features.playground;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;
import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.LocatorAssertions;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.DynamicPage;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** No fixed sleeps anywhere: every wait is an auto-retrying assertion or a condition. */
@UiTest
@DisplayName("Dynamic content")
class DynamicTest {

    @BeforeEach
    void openDynamic(DynamicPage dynamicPage) {
        dynamicPage.open();
    }

    @Test
    @Tag("DYN-01")
    @Tag("smoke")
    @DisplayName("waits for a random-length loading process")
    void randomLengthLoading(DynamicPage dynamicPage) {
        step("start: spinner shown, the button is disabled", () -> {
            dynamicPage.startLoading.click();
            assertThat(dynamicPage.spinner).isVisible();
            assertThat(dynamicPage.startLoading).isDisabled();
        });

        step("done: the text appears, the spinner goes", () -> {
            assertThat(dynamicPage.loadedText).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(5_000));
            assertThat(dynamicPage.spinner).isHidden();
        });
    }

    @Test
    @Tag("DYN-02")
    @DisplayName("element that is added to the DOM after a delay")
    void elementAddedLater(DynamicPage dynamicPage) {
        assertThat(dynamicPage.appearedText).isAttached(new LocatorAssertions.IsAttachedOptions().setTimeout(4_000));
    }

    @Test
    @Tag("DYN-03")
    @DisplayName("button becomes enabled after a countdown")
    void countdown(DynamicPage dynamicPage) {
        step("disabled during the countdown, enabled after it", () -> {
            assertThat(dynamicPage.countdownButton).isDisabled();
            assertThat(dynamicPage.countdownButton)
                    .isEnabled(new LocatorAssertions.IsEnabledOptions().setTimeout(5_000));
        });

        step("clicking it shows the result", () -> {
            dynamicPage.countdownButton.click();
            assertThat(dynamicPage.countdownResult).isVisible();
        });
    }

    @Test
    @Tag("DYN-04")
    @DisplayName("button with random id is found by structure, not by id")
    void randomIdButton(DynamicPage dynamicPage, Page page) {
        assertThat(dynamicPage.randomIdButton).hasAttribute("id", Pattern.compile(".+"));
        String idBefore = requireNonNull(dynamicPage.randomIdButton.getAttribute("id"), "the button has an id");

        step("two clicks count to 2", () -> {
            dynamicPage.randomIdButton.click();
            dynamicPage.randomIdButton.click();
            assertThat(dynamicPage.randomIdCounter).containsText("2");
        });

        step("after a reload the id is different, the same locator still finds it", () -> {
            page.reload();
            assertThat(dynamicPage.randomIdButton).not().hasAttribute("id", idBefore);
        });
    }

    @Test
    @Tag("DYN-05")
    @DisplayName("toast appears and disappears on its own")
    void toast(DynamicPage dynamicPage) {
        step("the toast appears", () -> {
            dynamicPage.showToast.click();
            assertThat(dynamicPage.toast).isVisible();
        });

        step(
                "and disappears on its own",
                () -> assertThat(dynamicPage.toast)
                        .isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(5_000)));
    }

    @Test
    @Tag("DYN-06")
    @DisplayName("constantly re-rendered element can still be asserted")
    void reRenderedElement(DynamicPage dynamicPage, Page page) {
        // The <p> is re-mounted every second; locators are re-resolved, so this is safe.
        int first = Integer.parseInt(requireNonNull(dynamicPage.ticker.getAttribute("data-tick"), "data-tick"));

        // Playwright Java has no expect.poll(): waitForCondition retries a check until it is true.
        page.waitForCondition(
                () -> Integer.parseInt(requireNonNull(dynamicPage.ticker.getAttribute("data-tick"), "data-tick"))
                        > first + 1,
                new Page.WaitForConditionOptions().setTimeout(4_000));
    }
}
