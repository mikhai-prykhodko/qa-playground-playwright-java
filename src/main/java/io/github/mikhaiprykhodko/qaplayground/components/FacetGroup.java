package io.github.mikhaiprykhodko.qaplayground.components;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import java.util.List;

/** One collapsible filter group. Root: {@code [data-testid="facet-group"][data-facet="…"]}. */
public final class FacetGroup extends BaseComponent {

    public final Locator title = root.locator("summary");
    public final Locator options = root.getByTestId("facet-option");

    public FacetGroup(Locator root) {
        super(root);
    }

    public Locator option(String value) {
        return root.locator("[data-testid=\"facet-option\"][data-value=\"" + value + "\"]");
    }

    public Locator checkbox(String value) {
        return option(value).getByRole(AriaRole.CHECKBOX);
    }

    /** The number shown next to an option, e.g. "Bags (3)" → 3. */
    public int count(String value) {
        String text = option(value).getByTestId("facet-count").textContent();

        return Integer.parseInt(text == null ? "0" : text.replaceAll("\\D", ""));
    }

    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON
    public List<String> values() {
        return (List<String>)
                requireNonNull(options.evaluateAll("els => els.map(e => e.getAttribute('data-value') ?? '')"));
    }

    public boolean isExpanded() {
        return Boolean.TRUE.equals(root.evaluate("el => el.open"));
    }
}
