package io.github.mikhaiprykhodko.qaplayground.components;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Map;

/** Size or colour picker (ARIA radio group). Root: {@code [data-testid="option-group"][data-option="size|color"]}. */
public final class OptionGroup extends BaseComponent {

    public enum Filter {
        ALL,
        AVAILABLE,
        UNAVAILABLE
    }

    public final Locator options = root.getByRole(AriaRole.RADIO);

    public OptionGroup(Locator root) {
        super(root);
    }

    public Locator option(String value) {
        return root.locator("[data-testid=\"option\"][data-value=\"" + value + "\"]");
    }

    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON: a list of maps
    public List<String> values(Filter filter) {
        List<Map<String, Object>> all = (List<Map<String, Object>>)
                requireNonNull(options.evaluateAll("els => els.map(e => ({ value: e.getAttribute('data-value') ?? '',"
                        + " available: e.getAttribute('data-available') === 'true' }))"));

        return all.stream()
                .filter(o ->
                        filter == Filter.ALL || (filter == Filter.AVAILABLE) == Boolean.TRUE.equals(o.get("available")))
                .map(o -> String.valueOf(o.get("value")))
                .toList();
    }

    /** Picks the first option that can actually be chosen; returns its value. */
    @Step("Choose the first available option")
    public String chooseFirstAvailable() {
        String value = values(Filter.AVAILABLE).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No available option in this group"));

        option(value).click();

        return value;
    }
}
