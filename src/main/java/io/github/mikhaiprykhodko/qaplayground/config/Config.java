package io.github.mikhaiprykhodko.qaplayground.config;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.mikhaiprykhodko.qaplayground.data.Lang;
import io.github.mikhaiprykhodko.qaplayground.data.Market;
import java.util.Locale;
import java.util.Optional;

/**
 * Settings for a test run. Every value is looked up in this order:
 *
 * <ol>
 *   <li>a JVM system property in dotted lower case: {@code -Dmarket=uk}, {@code -Dbase.url=https://…}
 *   <li>an environment variable: {@code MARKET=uk}, {@code BASE_URL=https://…}
 *   <li>the git-ignored {@code .env} file (template: {@code .env.example})
 *   <li>the default
 * </ol>
 *
 * <p>Same rule as the TypeScript repo: what you set for one run beats the local file, and an
 * explicitly empty value ({@code BASE_URL=}) means "not set" without falling back to the file.
 */
public final class Config {

    private static final Dotenv DOTENV =
            Dotenv.configure().ignoreIfMissing().ignoreIfMalformed().load();

    private Config() {}

    /** The value of {@code key} (environment-variable style, e.g. {@code BASE_URL}), or the fallback. */
    public static String get(String key, String fallback) {
        return find(key).orElse(fallback);
    }

    public static Optional<String> find(String key) {
        String property = key.toLowerCase(Locale.ROOT).replace('_', '.');

        // The first source that SETS the key decides, even with an empty value: `-Dbase.url=` or
        // `BASE_URL= make test` switch the .env value off (→ the pinned Docker image is started).
        for (String value : new String[] {System.getProperty(property), System.getenv(key), DOTENV.get(key, null)}) {
            if (value != null) {
                return value.isBlank() ? Optional.empty() : Optional.of(value.trim());
            }
        }

        return Optional.empty();
    }

    /** The market under test, e.g. {@code -Dmarket=uk}. Default: Switzerland. */
    public static Market market() {
        return Market.of(get("MARKET", "ch"));
    }

    /**
     * The language under test ({@code -Dlang=fr} or {@code UI_LANG=fr}); default: the market's first
     * language. The variable is not called LANG: that one is the operating system's locale.
     */
    public static Lang lang() {
        return Optional.ofNullable(System.getProperty("lang"))
                .filter(v -> !v.isBlank())
                .or(() -> find("UI_LANG"))
                .map(Lang::of)
                .orElse(market().languages().getFirst());
    }

    /** chromium, firefox or webkit. */
    public static String browser() {
        return get("BROWSER", "chromium").toLowerCase(Locale.ROOT);
    }

    public static boolean headless() {
        return !Boolean.parseBoolean(get("HEADED", "false"));
    }

    /** {@code -Dknown.issues=report}: known bugs fail for real (the bug-report run). */
    public static boolean reportKnownIssues() {
        return "report".equalsIgnoreCase(get("KNOWN_ISSUES", ""));
    }
}
