package io.github.mikhaiprykhodko.qaplayground.features.playground;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.Position;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.DialogsPage;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@UiTest
@DisplayName("Dialogs, tabs and windows")
class DialogsTest {

    @BeforeEach
    void openDialogs(DialogsPage dialogsPage) {
        dialogsPage.open();
    }

    @Nested
    @DisplayName("Native dialogs")
    class NativeDialogs {

        @Test
        @Tag("DLG-01")
        @DisplayName("accepts an alert and checks its message")
        void alert(DialogsPage dialogsPage, Page page) {
            AtomicReference<String> type = new AtomicReference<>();
            AtomicReference<String> message = new AtomicReference<>();

            page.onceDialog(dialog -> {
                type.set(dialog.type());
                message.set(dialog.message());
                dialog.accept();
            });
            dialogsPage.alertButton.click();

            step("an alert with the expected message opened", () -> {
                Assertions.assertThat(type.get()).isEqualTo("alert");
                Assertions.assertThat(message.get()).isEqualTo("Das ist ein Alert!");
            });

            step(
                    "accepting it is reported on the page",
                    () -> assertThat(dialogsPage.result).containsText("alert"));
        }

        @ParameterizedTest(name = "{0} a confirm dialog")
        @ValueSource(strings = {"accepts", "dismisses"})
        @Tag("DLG-02")
        @DisplayName("confirm dialog")
        void confirm(String action, DialogsPage dialogsPage, Page page) {
            boolean accept = "accepts".equals(action);

            page.onceDialog(dialog -> {
                if (accept) {
                    dialog.accept();
                } else {
                    dialog.dismiss();
                }
            });
            dialogsPage.confirmButton.click();

            assertThat(dialogsPage.result).containsText(accept ? "bestätigt" : "abgebrochen");
        }

        @Test
        @Tag("DLG-03")
        @DisplayName("types into a prompt dialog")
        void prompt(DialogsPage dialogsPage, Page page) {
            page.onceDialog(dialog -> dialog.accept("Ada Lovelace"));
            dialogsPage.promptButton.click();

            assertThat(dialogsPage.result).containsText("Ada Lovelace");
        }
    }

    @Nested
    @DisplayName("Tabs, windows, modals and hover")
    class TabsAndWindows {

        @Test
        @Tag("DLG-04")
        @Tag("smoke")
        @DisplayName("handles a link opening a new tab")
        void newTab(DialogsPage dialogsPage, BrowserContext context) {
            Page newTab = context.waitForPage(dialogsPage.newTabLink::click);

            step("the new tab shows its page", () -> {
                newTab.waitForLoadState();
                assertThat(newTab).hasURL(Pattern.compile("/new-tab$"));
                assertThat(newTab.getByTestId("new-tab-text")).isVisible();
            });
            newTab.close();
        }

        @Test
        @Tag("DLG-05")
        @DisplayName("handles a popup window")
        void popup(DialogsPage dialogsPage, Page page) {
            Page popup = page.waitForPopup(dialogsPage.popupButton::click);

            assertThat(popup.getByTestId("new-tab-text")).isVisible();
            popup.close();
        }

        @Test
        @Tag("DLG-06")
        @DisplayName("modal closes with the Escape key and receives focus")
        void modalEscape(DialogsPage dialogsPage, Page page) {
            step("the modal opens with focus on its close button", () -> {
                dialogsPage.openModalButton.click();
                assertThat(dialogsPage.modal).isVisible();
                assertThat(dialogsPage.closeModalButton).isFocused();
            });

            step("Escape closes it", () -> {
                page.keyboard().press("Escape");
                assertThat(dialogsPage.modal).isHidden();
            });
        }

        @Test
        @Tag("DLG-07")
        @DisplayName("modal closes on backdrop click but not on content click")
        void modalBackdrop(DialogsPage dialogsPage) {
            dialogsPage.openModalButton.click();

            step("a click on the content keeps it open", () -> {
                dialogsPage.modal.click();
                assertThat(dialogsPage.modal).isVisible();
            });

            step("a click on the backdrop closes it", () -> {
                dialogsPage.backdrop.click(new Locator.ClickOptions().setPosition(new Position(5, 5)));
                assertThat(dialogsPage.modal).isHidden();
            });
        }

        @Test
        @Tag("DLG-08")
        @DisplayName("tooltip is shown on hover")
        void tooltip(DialogsPage dialogsPage) {
            step("hidden before hover", () -> assertThat(dialogsPage.tooltip).isHidden());

            step("visible on hover", () -> {
                dialogsPage.tooltipHost.hover();
                assertThat(dialogsPage.tooltip).isVisible();
            });
        }

        @Test
        @Tag("DLG-09")
        @DisplayName("hover menu items are only clickable after hovering")
        void hoverMenu(DialogsPage dialogsPage) {
            step(
                    "the menu items are hidden before hover",
                    () -> assertThat(dialogsPage.menuItems.first()).isHidden());

            step("hover, then pick \"Einstellungen\"", () -> {
                dialogsPage.hoverMenu.hover();
                dialogsPage.menuItems.nth(1).click();
                assertThat(dialogsPage.menuResult).containsText("Einstellungen");
            });
        }
    }
}
