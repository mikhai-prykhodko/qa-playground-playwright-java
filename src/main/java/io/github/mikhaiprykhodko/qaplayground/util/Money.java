package io.github.mikhaiprykhodko.qaplayground.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.jspecify.annotations.Nullable;

/** Money maths for expected values. BigDecimal, so 0.1 + 0.2 is exactly 0.3. */
public final class Money {

    private Money() {}

    /** A {@code data-amount} attribute ("59.95") as a number; empty or missing → 0. */
    public static BigDecimal parse(@Nullable String amount) {
        return amount == null || amount.isBlank() ? BigDecimal.ZERO : new BigDecimal(amount.trim());
    }

    public static BigDecimal round2(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /** The VAT contained in a gross price: gross − gross / (1 + rate/100). */
    public static BigDecimal vatOf(BigDecimal gross, BigDecimal ratePercent) {
        BigDecimal net = gross.divide(BigDecimal.ONE.add(ratePercent.movePointLeft(2)), 10, RoundingMode.HALF_UP);

        return round2(gross.subtract(net));
    }

    /** Rounds to a step, e.g. 0.05 for Swiss cash rounding: 59.925 → 59.95. */
    public static BigDecimal roundToStep(BigDecimal amount, BigDecimal step) {
        BigDecimal steps = round2(amount).divide(step, 0, RoundingMode.HALF_UP);

        return round2(steps.multiply(step));
    }

    /**
     * Browsers and Java use different space characters in currency formats (narrow no-break space,
     * no-break space) and apostrophes (’ vs ') — normalise before comparing formatted amounts.
     */
    public static String normalizeSpaces(String text) {
        return text.replaceAll("[\\u00A0\\u202F\\u2009]", " ")
                .replace('’', '\'')
                .trim();
    }

    /** Compares amounts as the app writes them ("59.9" equals 59.90). */
    public static String plain(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
