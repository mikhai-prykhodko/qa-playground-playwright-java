package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A real bug in the app that a test found and that is not fixed yet: the link between a bug ticket and
 * the affected test ids. See {@link KnownIssues} for the register and what it does to a test.
 *
 * @param contexts market-language pairs where the bug shows ({@code "at-de"}); empty = all
 * @param platforms operating systems where it shows ({@code "linux"}, {@code "mac"}); empty = all
 * @param invocations rows of a parameterized test where it shows, by display name ({@code "/cart"});
 *     empty = all rows
 */
public record KnownIssue(
        String id,
        String description,
        List<String> tests,
        Set<String> contexts,
        Set<String> platforms,
        Set<String> invocations) {

    /** A bug affecting the given test ids everywhere; narrow it with {@link #onlyIn} / {@link #onlyOn}. */
    public static KnownIssue issue(String id, String description, String... tests) {
        return new KnownIssue(id, description, List.of(tests), Set.of(), Set.of(), Set.of());
    }

    /** Only in these market-language pairs, e.g. {@code onlyIn("ch-de", "ch-fr")}. */
    public KnownIssue onlyIn(String... marketLangs) {
        return new KnownIssue(id, description, tests, Set.of(marketLangs), platforms, invocations);
    }

    /** Only on these operating systems, e.g. {@code onlyOn("linux")} for a bug that shows with Linux fonts. */
    public KnownIssue onlyOn(String... operatingSystems) {
        return new KnownIssue(id, description, tests, contexts, Set.of(operatingSystems), invocations);
    }

    /** Only in these rows of a parameterized test, by display name, e.g. {@code onlyFor("/cart")}. */
    public KnownIssue onlyFor(String... displayNames) {
        return new KnownIssue(id, description, tests, contexts, platforms, Set.of(displayNames));
    }

    /** Whether this issue applies to a test (its tags and display name), in this market and on this OS. */
    public boolean appliesTo(Set<String> testTags, String displayName, String context, String platform) {
        return tests.stream().anyMatch(testTags::contains)
                && (contexts.isEmpty() || contexts.contains(context))
                && (platforms.isEmpty() || platforms.contains(platform))
                // JUnit 6 quotes string arguments in display names: "/\"cart\"" — compare without quotes
                && (invocations.isEmpty() || invocations.contains(displayName.replace("\"", "")));
    }

    /** "linux", "mac" or "windows" for the machine running the tests. */
    public static String currentPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

        if (os.contains("mac")) {
            return "mac";
        }

        return os.contains("win") ? "windows" : "linux";
    }

    @Override
    public String toString() {
        return id + ": " + description;
    }
}
