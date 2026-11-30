package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

/**
 * Header search. The app gives it NO test ids: everything is located by ARIA role and accessible
 * name — how most real sites have to be automated. Root: the role=search landmark.
 */
public final class SearchBox extends BaseComponent {

    public final Locator input = root.getByRole(AriaRole.COMBOBOX);
    public final Locator suggestions = root.getByRole(AriaRole.LISTBOX);
    public final Locator options = root.getByRole(AriaRole.OPTION);

    public SearchBox(Locator root) {
        super(root);
    }

    /** A suggestion by its visible product name (the option's accessible name also contains the price). */
    public Locator option(String productName) {
        return options.filter(new Locator.FilterOptions().setHasText(productName));
    }

    @Step("Type \"{term}\" in the search")
    public void type(String term) {
        input.fill(term);
    }

    /** Types and presses Enter without choosing a suggestion → the shop filtered by the term. */
    @Step("Search for \"{term}\"")
    public void submit(String term) {
        input.fill(term);
        input.press("Enter");
    }
}
