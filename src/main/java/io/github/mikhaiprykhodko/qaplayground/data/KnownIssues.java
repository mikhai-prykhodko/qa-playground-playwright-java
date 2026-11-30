package io.github.mikhaiprykhodko.qaplayground.data;

import static io.github.mikhaiprykhodko.qaplayground.data.KnownIssue.issue;

import java.util.List;

/**
 * Known issues: real bugs in the app that the tests found and that are not fixed yet. Same register and
 * bug numbers as the TS repo; entries are added here as their tests are ported.
 *
 * <p>The tests themselves know nothing about these bugs — they check correct behaviour and fail. This
 * register says WHICH failures are already known:
 *
 * <ul>
 *   <li>normal run: the failure is reported as <b>skipped</b> ("aborted") with the bug id, so the build
 *       stays green while the evidence (message, screenshot, trace) stays in the report;
 *   <li>{@code -Dknown.issues=report} ({@code make known-issues}): the markers are off and the tests fail
 *       for real (the bug report run);
 *   <li>when a bug is fixed, its test passes "unexpectedly" and FAILS with a message to remove the entry.
 * </ul>
 *
 * <p>Scope entries to where the bug actually exists ({@code onlyIn("at-de")}), so the same test must
 * still pass everywhere else. {@code make test-ids} fails when an entry points at a test id that does
 * not exist.
 */
public final class KnownIssues {

    public static final List<KnownIssue> ALL = List.of(
            issue("QA-1", "Austria: the cart charges 19% VAT instead of 20%", "CART-01")
                    .onlyIn("at-de"),
            issue("QA-2", "Germany: Klarna is missing from the payment methods", "CHK-01", "E2E-09", "NAV-03", "LOC-23")
                    .onlyIn("de-de"),
            issue(
                            "QA-3",
                            "Switzerland: free shipping starts above the threshold instead of at it (> instead of >=)",
                            "CART-04")
                    .onlyIn("ch-de", "ch-fr", "ch-it"),
            issue(
                            "QA-4",
                            "UK: order numbers use the region \"GB\" instead of the market code \"UK\"",
                            "E2E-09",
                            "E2E-11")
                    .onlyIn("uk-en"),
            issue("QA-5", "UK: lower-case postcodes (e.g. \"sw1a 1aa\") are rejected", "FORM-03")
                    .onlyIn("uk-en"),
            issue("QA-6", "French cart: \"Continue shopping\" button is not translated", "I18N-15")
                    .onlyIn("ch-fr")
                    .onlyFor("/cart"),
            issue("QA-7", "Italian pages format dates in US format (MM/DD/YYYY)", "I18N-03")
                    .onlyIn("ch-it"),
            issue("QA-8", "Logging out empties the cart", "E2E-03", "E2E-06").onlyIn("ch-de"),
            issue("QA-9", "Order confirmation sentence is missing the order number", "CHK-04")
                    .onlyIn("ch-de"),
            issue(
                            "QA-17",
                            "Switzerland: at 1024px the header breaks into two rows, the search jumps to the right",
                            "I18N-12")
                    .onlyIn("ch-de", "ch-fr", "ch-it"),

            // ── Accessibility ─────────────────────────────────────────────────────────────────
            // The a11y tests run in the reference market; each issue is scoped to its page (the row).
            issue(
                            "QA-10",
                            "Help center: low-contrast hint text, FAQ questions are mouse-only divs, h2→h5 jump,"
                                    + " \"Click here\" links",
                            "A11Y-01",
                            "WCAG-05",
                            "WCAG-06",
                            "WCAG-07")
                    .onlyFor("/help"),
            issue(
                            "QA-11",
                            "Contact form: placeholder-only name field, unlabelled topic select, \"Phone *\" not"
                                    + " required, no autocomplete, decorative image announced",
                            "A11Y-01",
                            "WCAG-01",
                            "WCAG-02",
                            "WCAG-03",
                            "WCAG-04")
                    .onlyFor("/contact"),
            issue(
                            "QA-12",
                            "Campaign page: carousel cannot be paused, animation ignores reduced motion, unnamed"
                                    + " social links, tiny share buttons, new tab without warning, fixed-width banner",
                            "A11Y-01",
                            "WCAG-08",
                            "WCAG-09",
                            "WCAG-10",
                            "WCAG-11")
                    .onlyFor("/campaign"),
            issue(
                            "QA-13",
                            "Legacy form: fields and select without labels, no autocomplete on the name field",
                            "A11Y-01",
                            "WCAG-02")
                    .onlyFor("/legacy"),
            issue(
                            "QA-14",
                            "Registration form: fields marked * are not required for assistive tech,"
                                    + " personal-data fields lack autocomplete",
                            "WCAG-02",
                            "WCAG-03")
                    .onlyFor("/forms"),
            issue("QA-15", "Dynamic page: live price ticker updates every second and cannot be paused", "WCAG-09")
                    .onlyFor("/dynamic"),
            issue("QA-16", "Tables: the filter field has only a placeholder, no label", "WCAG-01")
                    .onlyFor("/tables"),
            issue(
                            "QA-18",
                            "Registration form scrolls horizontally by 66px at 320px width on Linux (wider fonts"
                                    + " than macOS)",
                            "WCAG-11")
                    .onlyFor("/forms")
                    .onlyOn("linux"),
            issue(
                            "QA-19",
                            "Frames page: the button in the nested iframe has too little contrast (white on"
                                    + " #059669, 3.76:1, needs 4.5:1) — found by the Java axe binding, missed in TS",
                            "A11Y-01")
                    .onlyFor("/frames"));

    private KnownIssues() {}
}
