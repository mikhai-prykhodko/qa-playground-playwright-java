package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;

/**
 * Base for component objects: a part of the UI (header, banner, card, row…) found under a root
 * locator. Subclasses declare their elements as {@code public final Locator} fields scoped to the
 * root, so they never match something with the same test id elsewhere on the page:
 *
 * <pre>{@code
 * public final class CookieBanner extends BaseComponent {
 *     public final Locator acceptButton = root.getByTestId("cookie-accept");
 *     public CookieBanner(Locator root) { super(root); }
 * }
 * }</pre>
 *
 * <p>Locators are lazy (resolved on every action), so fields never go stale. Unlike in TypeScript,
 * Java needs the one-line constructor in every subclass.
 */
public abstract class BaseComponent {

    public final Locator root;

    protected BaseComponent(Locator root) {
        this.root = root;
    }
}
