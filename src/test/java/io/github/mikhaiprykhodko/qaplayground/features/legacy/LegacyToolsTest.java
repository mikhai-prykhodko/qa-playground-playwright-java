package io.github.mikhaiprykhodko.qaplayground.features.legacy;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.LegacyPage;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Functional tests of the legacy page through its page object (which uses CSS and XPath internally).
 * The tests themselves stay readable — the "how" lives in LegacyPage.
 */
@UiTest
@DisplayName("Legacy account tools")
class LegacyToolsTest {

    @BeforeEach
    void openLegacy(LegacyPage legacyPage) {
        legacyPage.open();
    }

    @Test
    @Tag("LEG-01")
    @DisplayName("order details expand and collapse")
    void detailsExpandAndCollapse(LegacyPage legacyPage) {
        step("\"details\" shows the 2 items of order A-20231", () -> {
            legacyPage.detailsLink("A-20231").click();
            assertThat(legacyPage.detailItems("A-20231")).hasCount(2);
        });

        step("a second click hides them", () -> {
            legacyPage.detailsLink("A-20231").click();
            assertThat(legacyPage.detailsRow("A-20231")).hasCount(0);
        });
    }

    @Test
    @Tag("LEG-02")
    @DisplayName("a cancelled order cannot be reordered, others can")
    void reorder(LegacyPage legacyPage) {
        step(
                "the cancelled order A-20412 has a disabled \"reorder\"",
                () -> assertThat(legacyPage.reorderButton("A-20412")).isDisabled());

        step("reordering A-20702 is confirmed", () -> {
            legacyPage.reorderButton("A-20702").click();
            assertThat(legacyPage.reorderMessage).containsText("A-20702");
        });
    }

    @Nested
    @DisplayName("newsletter form without labels")
    class Newsletter {

        @Test
        @Tag("LEG-03")
        @DisplayName("rejects an invalid e-mail")
        void invalidEmail(LegacyPage legacyPage) {
            legacyPage.email.fill("not-an-email");
            legacyPage.subscribeButton.click();
            assertThat(legacyPage.message).hasClass(Pattern.compile("msg-err"));
            assertThat(legacyPage.message).hasText("Please enter a valid e-mail address.");
        }

        @Test
        @Tag("LEG-04")
        @DisplayName("requires the consent checkbox")
        void requiresConsent(LegacyPage legacyPage) {
            legacyPage.email.fill("anna@example.com");
            legacyPage.subscribeButton.click();
            assertThat(legacyPage.message).hasText("You must agree to receive e-mails.");
        }

        @Test
        @Tag("LEG-05")
        @DisplayName("subscribes with the chosen frequency; Clear resets everything")
        void subscribeAndClear(LegacyPage legacyPage) {
            step("subscribe daily: confirmed with the address and frequency", () -> {
                legacyPage.email.fill("anna@example.com");
                legacyPage.nameByCaption.fill("Anna");
                legacyPage.frequency.selectOption("daily");
                legacyPage.agree.check();
                legacyPage.subscribeButton.click();
                assertThat(legacyPage.message).hasClass(Pattern.compile("msg-ok"));
                assertThat(legacyPage.message).containsText("anna@example.com will receive the daily newsletter");
            });

            step("\"Clear\" empties the form and the message", () -> {
                legacyPage.clearButton.click();
                assertThat(legacyPage.email).hasValue("");
                assertThat(legacyPage.agree).not().isChecked();
                assertThat(legacyPage.message).hasCount(0);
            });
        }
    }

    @Nested
    @DisplayName("third-party support chat")
    class SupportChat {

        @Test
        @Tag("LEG-06")
        @DisplayName("opens, sends a message and gets an automatic reply")
        void chat(LegacyPage legacyPage) {
            step("the bubble opens the chat with focus in the input", () -> {
                legacyPage.chatBubble.click();
                assertThat(legacyPage.chatDialog).isVisible();
                assertThat(legacyPage.chatInput).isFocused();
            });

            step("a sent message appears in the log", () -> {
                legacyPage.chatInput.fill("Where is my order A-20598?");
                legacyPage.chatSend.click();
                assertThat(legacyPage.chatLog.getByText("Where is my order A-20598?"))
                        .isVisible();
            });

            step(
                    "an automatic reply follows",
                    () -> assertThat(legacyPage.chatLog.getByText("An agent will reply shortly"))
                            .isVisible());
        }

        @Test
        @Tag("LEG-07")
        @DisplayName("the bubble is found by its tooltip too, and toggles the panel")
        void bubbleByTooltip(LegacyPage legacyPage, Page page) {
            Locator bubble = page.getByTitle("Chat with us");

            step("a click opens the panel", () -> {
                bubble.click();
                assertThat(bubble).hasAttribute("aria-expanded", "true");
            });

            step("a second click closes it", () -> {
                bubble.click();
                assertThat(legacyPage.chatDialog).isHidden();
            });
        }
    }
}
