package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;

/** Shop sidebar. Root: {@code [data-testid="filter-panel"]}. */
public final class FilterPanel extends BaseComponent {

    public final FacetGroup category =
            new FacetGroup(root.locator("[data-testid=\"facet-group\"][data-facet=\"category\"]"));
    public final FacetGroup availability =
            new FacetGroup(root.locator("[data-testid=\"facet-group\"][data-facet=\"availability\"]"));
    public final Locator priceMin = root.getByTestId("price-min");
    public final Locator priceMax = root.getByTestId("price-max");
    public final Locator clearButton = root.getByTestId("clear-filters");

    public FilterPanel(Locator root) {
        super(root);
    }
}
