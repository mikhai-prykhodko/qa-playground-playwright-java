package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.Locale;

/** Everything a page object needs to know about the current tenant: market, language and expected texts. */
public record MarketContext(Market market, Lang lang, Locale locale, Texts texts) {

    public static MarketContext of(Market market, Lang lang) {
        if (!market.languages().contains(lang)) {
            throw new IllegalArgumentException(
                    market + " has no language " + lang + " (has " + market.languages() + ")");
        }

        return new MarketContext(market, lang, market.locale(lang), Texts.of(lang));
    }

    /** "ch/de" — the URL prefix of every page in this market and language. */
    public String urlPrefix() {
        return market.code() + "/" + lang.code();
    }

    @Override
    public String toString() {
        return market.code() + "-" + lang.code();
    }
}
