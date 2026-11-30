package io.github.mikhaiprykhodko.qaplayground.features.playground;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.FramesPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Frames & Shadow DOM")
class FramesTest {

    @BeforeEach
    void openFrames(FramesPage framesPage) {
        framesPage.open();
    }

    @Test
    @Tag("FRM-01")
    @Tag("smoke")
    @DisplayName("interacts with elements inside an iframe")
    void iframe(FramesPage framesPage) {
        step("type a name in the frame and press \"greet\"", () -> {
            framesPage.simpleFrame.getByTestId("frame-name").fill("Playwright");
            framesPage.simpleFrame.getByTestId("frame-greet").click();
        });

        step(
                "the greeting inside the frame uses the name",
                () -> assertThat(framesPage.simpleFrame.getByTestId("frame-output"))
                        .hasText("Hello, Playwright!"));
    }

    @Test
    @Tag("FRM-02")
    @DisplayName("reaches a button inside nested iframes")
    void nestedIframes(FramesPage framesPage) {
        step(
                "the outer frame is loaded",
                () -> assertThat(framesPage.outerFrame.getByTestId("outer-text"))
                        .isVisible());

        step("the button in the inner frame reacts to a click", () -> {
            Locator button = framesPage.innerFrame.getByTestId("inner-button");

            button.click();
            assertThat(button).hasText("Clicked inside nested frame");
        });
    }

    @Test
    @Tag("FRM-03")
    @DisplayName("clicks buttons inside a shadow root")
    void shadowRoot(FramesPage framesPage) {
        step("+ three times, − once: the counter shows 2", () -> {
            framesPage.shadowIncrement.click();
            framesPage.shadowIncrement.click();
            framesPage.shadowIncrement.click();
            framesPage.shadowDecrement.click();
            assertThat(framesPage.shadowCount).hasText("2");
        });
    }

    @Test
    @Tag("FRM-04")
    @DisplayName("reads text from nested shadow roots")
    void nestedShadowRoots(FramesPage framesPage) {
        assertThat(framesPage.shadowUserCard.getByTestId("shadow-user-name")).hasText("Anna Müller");
        // <qa-badge> is a shadow host inside another shadow root.
        assertThat(framesPage.shadowUserCard.getByTestId("shadow-badge")).hasText("admin");
    }
}
