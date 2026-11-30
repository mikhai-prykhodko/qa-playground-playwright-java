package io.github.mikhaiprykhodko.qaplayground.components;

import com.microsoft.playwright.Locator;

/**
 * A review. Replies use the same markup and test id (review-card nested in review-card), so this
 * card's own fields take the FIRST match: in DOM order that is the card itself, its replies come
 * after it.
 */
public final class ReviewCard extends BaseComponent {

    public final Locator helpfulButton = root.getByTestId("helpful-button");
    public final Locator replies = root.getByTestId("review-replies").getByTestId("review-card");

    public ReviewCard(Locator root) {
        super(root);
    }

    /** "Helpful (12)" → 12. */
    public int helpfulCount() {
        String label = helpfulButton.textContent();

        return Integer.parseInt(label == null ? "0" : label.replaceAll("\\D", ""));
    }
}
