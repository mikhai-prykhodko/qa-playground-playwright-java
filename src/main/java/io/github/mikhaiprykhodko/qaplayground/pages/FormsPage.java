package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FilePayload;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public final class FormsPage extends BasePage {

    /** Registration data; optional fields are left untouched when empty. */
    public record Registration(
            String firstName,
            String lastName,
            String email,
            String password,
            Optional<String> birthDate,
            String postalCode,
            Optional<String> phone,
            String gender,
            List<String> interests,
            Optional<String> contact,
            Optional<Integer> experience,
            boolean newsletter,
            Optional<FilePayload> cv,
            Optional<String> comments,
            boolean acceptTerms) {}

    public final Locator firstName = page.getByTestId("first-name");
    public final Locator lastName = page.getByTestId("last-name");
    public final Locator email = page.getByTestId("email");
    public final Locator password = page.getByTestId("password");
    public final Locator passwordStrength = page.getByTestId("password-strength");
    public final Locator birthDate = page.getByTestId("birth-date");
    public final Locator postalCode = page.getByTestId("postal-code");
    public final Locator phonePrefix = page.getByTestId("phone-prefix");
    public final Locator phone = page.getByTestId("phone");
    public final Locator contactTrigger = page.getByTestId("contact-select-trigger");
    public final Locator experience = page.getByTestId("experience");
    public final Locator experienceLabel = page.getByTestId("experience-label");
    public final Locator newsletter = page.getByTestId("newsletter");
    public final Locator cvUpload = page.getByTestId("cv-upload");
    public final Locator cvName = page.getByTestId("cv-name");
    public final Locator terms = page.getByTestId("terms");
    public final Locator submitButton = page.getByTestId("submit");
    public final Locator resetButton = page.getByTestId("reset");
    public final Locator success = page.getByTestId("form-success");
    public final Locator result = page.getByTestId("form-result");
    /** The comments textarea has no test id on purpose — located via its accessible role and name. */
    public final Locator comments = page.getByRole(
            AriaRole.TEXTBOX,
            new Page.GetByRoleOptions()
                    .setName(Pattern.compile("comments|kommentare|commentaires|commenti", Pattern.CASE_INSENSITIVE)));

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public FormsPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "forms";
    }

    public Locator genderRadio(String value) {
        return page.locator("input[name=\"gender\"][value=\"" + value + "\"]");
    }

    public Locator interestCheckbox(String value) {
        return page.locator("input[name=\"interests\"][value=\"" + value + "\"]");
    }

    public Locator fieldError(String field) {
        return page.getByTestId("error-" + field);
    }

    /** The password is not part of the step name: step parameters end up in reports. */
    public void fill(Registration data) {
        Allure.step("Fill in the registration for " + data.firstName() + " " + data.lastName(), () -> {
            firstName.fill(data.firstName());
            lastName.fill(data.lastName());
            email.fill(data.email());
            password.fill(data.password());
            data.birthDate().ifPresent(birthDate::fill);
            postalCode.fill(data.postalCode());
            data.phone().ifPresent(phone::fill);
            genderRadio(data.gender()).check();
            data.interests().forEach(i -> interestCheckbox(i).check());
            data.contact().ifPresent(contact -> {
                contactTrigger.click();
                page.getByRole(AriaRole.LISTBOX)
                        .getByRole(AriaRole.OPTION)
                        .nth(List.of("email", "phone", "post").indexOf(contact))
                        .click();
            });
            data.experience().ifPresent(years -> experience.fill(String.valueOf(years)));

            if (data.newsletter()) {
                newsletter.click();
            }

            data.cv().ifPresent(cvUpload::setInputFiles);
            data.comments().ifPresent(comments::fill);

            if (data.acceptTerms()) {
                terms.check();
            }
        });
    }

    @Step("Submit the registration")
    public void submit() {
        submitButton.click();
    }
}
