package io.github.mikhaiprykhodko.qaplayground.features.playground;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FilePayload;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.github.mikhaiprykhodko.qaplayground.junit.UiTest;
import io.github.mikhaiprykhodko.qaplayground.pages.FormsPage;
import io.github.mikhaiprykhodko.qaplayground.pages.FormsPage.Registration;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@UiTest
@DisplayName("Registration form")
class FormsTest {

    private static Registration validUser(String postalCode) {
        return new Registration(
                "Anna",
                "Müller",
                "anna.mueller@example.com",
                "Str0ng!Pass",
                Optional.of("1990-05-17"),
                postalCode,
                Optional.of("79 123 45 67"),
                "female",
                List.of("music", "tech"),
                Optional.of("phone"),
                Optional.of(7),
                true,
                Optional.of(
                        new FilePayload("cv.pdf", "application/pdf", "%PDF-1.4 demo".getBytes(StandardCharsets.UTF_8))),
                Optional.of("Hello from Playwright"),
                true);
    }

    @BeforeEach
    void openForm(FormsPage formsPage) {
        formsPage.open();
    }

    @Test
    @Tag("FORM-01")
    @Tag("smoke")
    @Tag("market")
    @DisplayName("submits a complete valid registration")
    void submitsValidRegistration(FormsPage formsPage, MarketContext ctx) {
        String postal = ctx.market().postal().valid().getFirst();

        formsPage.fill(validUser(postal));
        formsPage.submit();

        step(
                "the success message is shown",
                () -> assertThat(formsPage.success)
                        .containsText(ctx.texts().forms().success()));

        JsonObject result = JsonParser.parseString(formsPage.result.innerText()).getAsJsonObject();

        step("the submitted data is complete, with the market phone prefix", () -> {
            Assertions.assertThat(result.get("market").getAsString())
                    .isEqualTo(ctx.market().code());
            Assertions.assertThat(result.get("firstName").getAsString()).isEqualTo("Anna");
            Assertions.assertThat(result.get("postalCode").getAsString()).isEqualTo(postal);
            Assertions.assertThat(result.get("phone").getAsString())
                    .isEqualTo(ctx.market().phonePrefix() + " 79 123 45 67");
            Assertions.assertThat(result.get("gender").getAsString()).isEqualTo("female");
            Assertions.assertThat(result.getAsJsonArray("interests").asList())
                    .extracting(JsonElement::getAsString)
                    .containsExactly("music", "tech");
            Assertions.assertThat(result.get("contact").getAsString()).isEqualTo("phone");
            Assertions.assertThat(result.get("experience").getAsInt()).isEqualTo(7);
            Assertions.assertThat(result.get("newsletter").getAsBoolean()).isTrue();
            Assertions.assertThat(result.get("cv").getAsString()).isEqualTo("cv.pdf");
            Assertions.assertThat(result.get("terms").getAsBoolean()).isTrue();
        });

        step(
                "the password is never echoed back",
                () -> Assertions.assertThat(result.has("password")).isFalse());
    }

    @Test
    @Tag("FORM-02")
    @Tag("market")
    @DisplayName("shows required-field errors on empty submit")
    void requiredFieldErrors(FormsPage formsPage, MarketContext ctx) {
        formsPage.submit();

        step("every required field shows \"required\"", () -> {
            for (String field : List.of("firstName", "lastName", "email", "postalCode", "gender")) {
                assertThat(formsPage.fieldError(field))
                        .hasText(ctx.texts().forms().required());
            }

            assertThat(formsPage.fieldError("terms")).isVisible();
        });

        step("nothing is submitted", () -> assertThat(formsPage.success).isHidden());
    }

    @Nested
    @Tag("market")
    @DisplayName("market-specific postal code validation")
    class PostalCodes {

        @Test
        @Tag("FORM-03")
        @DisplayName("accepts valid postal codes")
        void acceptsValid(FormsPage formsPage, MarketContext ctx) {
            for (String code : ctx.market().postal().valid()) {
                step("\"" + code + "\" is accepted", () -> {
                    formsPage.postalCode.fill(code);
                    formsPage.submit();
                    assertThat(formsPage.fieldError("postalCode")).isHidden();
                });
            }
        }

        @Test
        @Tag("FORM-04")
        @DisplayName("rejects invalid postal codes")
        void rejectsInvalid(FormsPage formsPage, MarketContext ctx) {
            String error =
                    ctx.texts().forms().postalError(ctx.texts().marketName().get(ctx.market()));

            for (String code : ctx.market().postal().invalid()) {
                step("\"" + code + "\" is rejected", () -> {
                    formsPage.postalCode.fill(code);
                    formsPage.submit();
                    assertThat(formsPage.fieldError("postalCode")).hasText(error);
                });
            }
        }
    }

    @Test
    @Tag("FORM-05")
    @Tag("market")
    @DisplayName("phone prefix matches the market")
    void phonePrefix(FormsPage formsPage, MarketContext ctx) {
        assertThat(formsPage.phonePrefix).hasText(ctx.market().phonePrefix());
    }

    @ParameterizedTest(name = "password \"{0}\" is rated {1}")
    @CsvSource({"abc, weak", "abcdefgh, weak", "abcdefg1, medium", "Abcdef1!, strong"})
    @Tag("FORM-06")
    @DisplayName("password strength meter")
    void passwordStrength(String password, String strength, FormsPage formsPage) {
        formsPage.password.fill(password);
        assertThat(formsPage.passwordStrength).hasAttribute("data-strength", strength);
    }

    @Test
    @Tag("FORM-07")
    @DisplayName("range slider, toggle and file upload update their labels")
    void sliderToggleUpload(FormsPage formsPage) {
        step("the slider at 15 shows 15 years", () -> {
            formsPage.experience.fill("15");
            assertThat(formsPage.experienceLabel).containsText("15");
        });

        step("the newsletter switch toggles on", () -> {
            assertThat(formsPage.newsletter).hasAttribute("aria-checked", "false");
            formsPage.newsletter.click();
            assertThat(formsPage.newsletter).hasAttribute("aria-checked", "true");
        });

        step("the uploaded file name is shown", () -> {
            formsPage.cvUpload.setInputFiles(
                    new FilePayload("resume.txt", "text/plain", "hi".getBytes(StandardCharsets.UTF_8)));
            assertThat(formsPage.cvName).hasText("resume.txt");
        });
    }

    @Test
    @Tag("FORM-08")
    @DisplayName("custom dropdown is operable by keyboard")
    void dropdownKeyboard(FormsPage formsPage, Page page) {
        step("Enter opens the list", () -> {
            formsPage.contactTrigger.focus();
            page.keyboard().press("Enter");
            assertThat(page.getByRole(AriaRole.LISTBOX)).isVisible();
        });

        step("Escape closes it", () -> {
            page.keyboard().press("Escape");
            assertThat(page.getByRole(AriaRole.LISTBOX)).isHidden();
        });
    }

    @Test
    @Tag("FORM-09")
    @DisplayName("reset clears all fields")
    void resetClears(FormsPage formsPage) {
        formsPage.fill(validUser("8001"));

        step("\"reset\" empties text fields and unchecks boxes", () -> {
            formsPage.resetButton.click();
            assertThat(formsPage.firstName).hasValue("");
            assertThat(formsPage.terms).not().isChecked();
            assertThat(formsPage.comments).hasValue("");
        });
    }
}
