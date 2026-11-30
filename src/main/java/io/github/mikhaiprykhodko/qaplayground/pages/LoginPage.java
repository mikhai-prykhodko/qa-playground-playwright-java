package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Allure;

/**
 * Uses user-facing locators — the recommended default when the markup is accessible: fields by their
 * label, the button by role and name. Texts come from the market context, so the same page object
 * works in every language.
 */
public final class LoginPage extends BasePage {

    public final Locator form = page.getByTestId("login-form");
    public final Locator username =
            form.getByLabel(ctx.texts().login().username(), new Locator.GetByLabelOptions().setExact(true));
    public final Locator password =
            form.getByLabel(ctx.texts().login().password(), new Locator.GetByLabelOptions().setExact(true));
    public final Locator submit = form.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(ctx.texts().login().submit()));
    public final Locator error = form.getByRole(AriaRole.ALERT);

    public LoginPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "login";
    }

    /**
     * A step without recorded parameters: Allure stores step parameters in its result files (masking
     * only hides them in the report UI), and a password must not end up in CI artifacts.
     */
    public void login(String username, String password) {
        Allure.step("Log in as " + (username.isEmpty() ? "(empty)" : username), () -> {
            this.username.fill(username);
            this.password.fill(password);
            submit.click();
        });
    }
}
