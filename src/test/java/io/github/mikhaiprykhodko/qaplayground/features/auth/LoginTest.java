package io.github.mikhaiprykhodko.qaplayground.features.auth;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.github.mikhaiprykhodko.qaplayground.config.AppUnderTest;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.data.Texts;
import io.github.mikhaiprykhodko.qaplayground.data.User;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.LoginPage;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@UiTest
@DisplayName("Login")
class LoginTest {

    @BeforeEach
    void openLoginPage(LoginPage loginPage) {
        loginPage.open();
    }

    @Test
    @Tag("AUTH-01")
    @Tag("smoke")
    @Tag("market")
    @DisplayName("standard user can log in and out")
    void standardUserCanLogInAndOut(LoginPage loginPage, Page page, MarketContext ctx) {
        User user = User.STANDARD;

        step("log in: back on the home page, greeted by name", () -> {
            loginPage.login(user.username(), user.password());
            assertThat(page).hasURL(Pattern.compile("/" + ctx.urlPrefix() + "$"));
            assertThat(loginPage.header.loggedInUser).containsText(user.displayName());
        });

        step("log out: the login link is back", () -> {
            loginPage.header.logout();
            assertThat(loginPage.header.loginLink).isVisible();
        });
    }

    /** Data-driven negative scenarios: one invocation per row. */
    @SuppressWarnings("ImmutableEnumChecker") // the functions are stateless method references
    enum NegativeCase {
        WRONG_PASSWORD(User.STANDARD.username(), "wrong", Texts.Login::invalid),
        UNKNOWN_USER("ghost_user", User.STANDARD.password(), Texts.Login::invalid),
        LOCKED_USER(User.LOCKED.username(), User.LOCKED.password(), Texts.Login::locked),
        EMPTY_CREDENTIALS("", "", Texts.Login::required);

        final String username;
        final String password;
        final Function<Texts.Login, String> error;

        NegativeCase(String username, String password, Function<Texts.Login, String> error) {
            this.username = username;
            this.password = password;
            this.error = error;
        }

        @Override
        public String toString() {
            return name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        }
    }

    @ParameterizedTest(name = "shows a translated error for {0}")
    @EnumSource(NegativeCase.class)
    @Tag("AUTH-02")
    @Tag("market")
    @DisplayName("shows a translated error for invalid credentials")
    void showsTranslatedError(NegativeCase c, LoginPage loginPage, MarketContext ctx) {
        loginPage.login(c.username, c.password);

        step("the error is shown in the market language, the user stays logged out", () -> {
            assertThat(loginPage.error).hasText(c.error.apply(ctx.texts().login()));
            assertThat(loginPage.header.loginLink).isVisible();
        });
    }

    @Test
    @Tag("AUTH-03")
    @DisplayName("session survives a page reload but not a new browser context")
    void sessionSurvivesReloadButNotNewContext(LoginPage loginPage, Page page, Browser browser, MarketContext ctx) {
        User user = User.ADMIN;

        step("log in", () -> {
            loginPage.login(user.username(), user.password());
            assertThat(loginPage.header.loggedInUser).isVisible();
        });

        step("still logged in after a reload", () -> {
            page.reload();
            assertThat(loginPage.header.loggedInUser).containsText(user.displayName());
        });

        step("a new browser context is logged out", () -> {
            try (BrowserContext other =
                    browser.newContext(new Browser.NewContextOptions().setBaseURL(AppUnderTest.baseUrl()))) {
                Page otherPage = other.newPage();

                otherPage.navigate(ctx.urlPrefix());
                assertThat(otherPage.getByTestId("login-link")).isVisible();
            }
        });
    }
}
