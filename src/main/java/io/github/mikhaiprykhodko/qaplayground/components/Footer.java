package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import java.util.regex.Pattern;

/**
 * Site footer — no test ids, only landmarks and text. Root: {@code <footer>} (role contentinfo).
 * Columns are {@code <nav>} elements named by their heading ("Help", "Legal" …).
 */
public final class Footer extends BaseComponent {

    public final Locator columns = root.getByRole(AriaRole.NAVIGATION);
    public final Locator links = columns.getByRole(AriaRole.LINK);
    public final Locator copyright = root.getByText(Pattern.compile("^© \\d{4} QA Playground"));
    public final Locator backToTop = root.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("↑"));

    public Footer(Locator root) {
        super(root);
    }

    public Locator column(Pattern name) {
        return root.getByRole(AriaRole.NAVIGATION, new Locator.GetByRoleOptions().setName(name));
    }

    public Locator link(String name) {
        return root.getByRole(
                AriaRole.LINK, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }

    /** Payment badges carry a title like "TWINT accepted" — getByTitle matches a substring. */
    public Locator paymentBadge(String method) {
        return root.getByTitle(method);
    }
}
