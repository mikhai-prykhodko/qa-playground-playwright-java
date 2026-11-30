package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.Locale;

/** UI languages of the app; the code is the URL segment ({@code /ch/fr/…}). */
public enum Lang {
    EN,
    DE,
    FR,
    IT;

    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Lang of(String code) {
        return valueOf(code.trim().toUpperCase(Locale.ROOT));
    }
}
