package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Localization rules per market and language — the expectations of the i18n tests. Written from the
 * business and linguistic rules, not copied from the app. Same data as {@code localization.ts}.
 */
public final class Localization {

    /** Pages checked by the localization tests (relative to /{market}/{lang}/). */
    public static final List<String> PAGES = List.of(
            "", "login", "forms", "dynamic", "tables", "dialogs", "shop", "cart", "info/privacy", "shop/p-unknown");

    /** Words that are legitimately identical in English and the target language. */
    public static final Map<Lang, Set<String>> SAME_AS_ENGLISH = Map.of(
            Lang.EN, Set.of(),
            // "QA Playground" is the brand (home page h1)
            Lang.DE,
                    Set.of(
                            "QA Playground",
                            "Name",
                            "Shop",
                            "Frames & Shadow DOM",
                            "Min",
                            "Max",
                            "Status",
                            "Outdoor",
                            "Legacy",
                            "Sport",
                            "Filter",
                            "Team",
                            "TWINT",
                            "PayPal",
                            "Klarna"),
            Lang.FR,
                    Set.of(
                            "QA Playground",
                            "Frames & Shadow DOM",
                            "Min",
                            "Max",
                            "Menu",
                            "Date",
                            "Actions",
                            "Contact",
                            "Description",
                            "Volume",
                            "Total",
                            "Sport",
                            "Filtres",
                            "Images",
                            "TWINT",
                            "PayPal",
                            "Klarna"),
            Lang.IT,
                    Set.of(
                            "QA Playground",
                            "Austria",
                            "Home",
                            "Frames & Shadow DOM",
                            "Min",
                            "Max",
                            "Menu",
                            "Password",
                            "Outdoor",
                            "Legacy",
                            "Sport",
                            "Staff",
                            "Privacy",
                            "TWINT",
                            "PayPal",
                            "Klarna"));

    /** German regional spelling: Switzerland never writes ß; Germany and Austria do. */
    public static final Pattern SWISS_SPELLINGS = Pattern.compile(
            "\\b(grösse\\w*|einheitsgrösse|strasse|schliessen|heiss\\w*|gemäss|weiss)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public static final Pattern ESZETT = Pattern.compile("ß");

    /**
     * How money must look, per market and language. {@code minGroupingDigits} (Unicode CLDR): Italian only
     * inserts a thousands separator from 5 integer digits on — "3861" but "38’610".
     */
    public record MoneyFormat(Pattern pattern, Pattern group, int minGroupingDigits) {}

    public static final Map<String, MoneyFormat> MONEY_FORMAT = Map.of(
            "ch-de",
                    new MoneyFormat(Pattern.compile("^CHF\\s?[\\d’']+\\.\\d{2}$"), Pattern.compile("\\d[’']\\d{3}"), 1),
            "ch-it",
                    new MoneyFormat(Pattern.compile("^CHF\\s?[\\d’']+\\.\\d{2}$"), Pattern.compile("\\d[’']\\d{3}"), 2),
            "ch-fr",
                    new MoneyFormat(
                            Pattern.compile("^[\\d’'\\s\\u00A0\\u202F]+[.,]\\d{2}\\s?CHF$"),
                            Pattern.compile("\\d[’'\\s\\u00A0\\u202F]\\d{3}"),
                            1),
            "de-de", new MoneyFormat(Pattern.compile("^[\\d.]+,\\d{2}\\s?€$"), Pattern.compile("\\d\\.\\d{3}"), 1),
            "at-de",
                    new MoneyFormat(
                            Pattern.compile("^€\\s?[\\d.\\s\\u00A0]+,\\d{2}$"),
                            Pattern.compile("\\d[.\\s\\u00A0]\\d{3}"),
                            1),
            "uk-en", new MoneyFormat(Pattern.compile("^£[\\d,]+\\.\\d{2}$"), Pattern.compile("\\d,\\d{3}"), 1));

    /** Short date format per market: day.month.year everywhere except the UK (day/month/year). */
    public static final Map<Market, Pattern> DATE_FORMAT = Map.of(
            Market.CH, Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{4}$"),
            Market.DE, Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{4}$"),
            Market.AT, Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{4}$"),
            Market.UK, Pattern.compile("^\\d{2}/\\d{2}/\\d{4}$"));

    /** Glossary: the same concept must use the same word everywhere it appears. */
    public record Terms(Pattern cart, Pattern checkout) {}

    public static final Map<Lang, Terms> GLOSSARY = Map.of(
            Lang.EN,
                    new Terms(
                            Pattern.compile("cart", Pattern.CASE_INSENSITIVE),
                            Pattern.compile("checkout", Pattern.CASE_INSENSITIVE)),
            Lang.DE,
                    new Terms(
                            Pattern.compile("warenkorb", Pattern.CASE_INSENSITIVE),
                            Pattern.compile("kasse", Pattern.CASE_INSENSITIVE)),
            Lang.FR,
                    new Terms(
                            Pattern.compile("panier", Pattern.CASE_INSENSITIVE),
                            Pattern.compile("caisse", Pattern.CASE_INSENSITIVE)),
            Lang.IT,
                    new Terms(
                            Pattern.compile("carrello", Pattern.CASE_INSENSITIVE),
                            Pattern.compile("cassa", Pattern.CASE_INSENSITIVE)));

    private Localization() {}

    /** The money format of a market and language, if the rules define one. */
    public static Optional<MoneyFormat> moneyFormat(MarketContext ctx) {
        return Optional.ofNullable(MONEY_FORMAT.get(ctx.toString()));
    }
}
