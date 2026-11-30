package io.github.mikhaiprykhodko.qaplayground.data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Expected behaviour per market — written independently from the app source, so the tests act as a
 * specification rather than a mirror. Same data as {@code src/data/markets.ts} in the TS repo.
 */
@SuppressWarnings("ImmutableEnumChecker") // the lists are List.of(…), which cannot be modified
public enum Market {
    CH(
            "CH",
            List.of(Lang.DE, Lang.FR, Lang.IT),
            "CHF",
            "8.1",
            "+41",
            "revDSG",
            new PostalCodes(List.of("8001", "1201", "6900"), List.of("0123", "80011", "ABCD")),
            List.of("card", "twint", "invoice"),
            "9.90",
            "100",
            "0.05"),
    DE(
            "DE",
            List.of(Lang.DE),
            "EUR",
            "19",
            "+49",
            "DSGVO",
            new PostalCodes(List.of("10115", "80331"), List.of("1011", "101155", "AB123")),
            List.of("card", "klarna", "paypal"),
            "4.95",
            "50",
            "0.01"),
    AT(
            "AT",
            List.of(Lang.DE),
            "EUR",
            "20",
            "+43",
            "DSGVO",
            new PostalCodes(List.of("1010", "8010"), List.of("0101", "10101", "WIEN")),
            List.of("card", "eps", "paypal"),
            "5.90",
            "60",
            "0.01"),
    UK(
            "GB",
            List.of(Lang.EN),
            "GBP",
            "20",
            "+44",
            "UK GDPR",
            new PostalCodes(List.of("SW1A 1AA", "M1 1AE", "EC1A1BB", "sw1a 1aa"), List.of("12345", "SW1A", "ABC DEF")),
            List.of("card", "paypal"),
            "3.99",
            "40",
            "0.01");

    /** Shop-wide rule: at or below this stock a product shows "only N left". */
    public static final int LOW_STOCK_THRESHOLD = 5;

    private final String region;
    private final List<Lang> languages;
    private final String currency;
    private final BigDecimal vatRate;
    private final String phonePrefix;
    private final String privacyLaw;
    private final PostalCodes postal;
    private final List<String> payments;
    private final BigDecimal shippingFee;
    private final BigDecimal freeShippingFrom;
    private final BigDecimal roundingStep;

    Market(
            String region,
            List<Lang> languages,
            String currency,
            String vatRate,
            String phonePrefix,
            String privacyLaw,
            PostalCodes postal,
            List<String> payments,
            String shippingFee,
            String freeShippingFrom,
            String roundingStep) {
        this.region = region;
        this.languages = languages;
        this.currency = currency;
        this.vatRate = new BigDecimal(vatRate);
        this.phonePrefix = phonePrefix;
        this.privacyLaw = privacyLaw;
        this.postal = postal;
        this.payments = payments;
        this.shippingFee = new BigDecimal(shippingFee);
        this.freeShippingFrom = new BigDecimal(freeShippingFrom);
        this.roundingStep = new BigDecimal(roundingStep);
    }

    /** Valid and invalid postal codes of a market. */
    public record PostalCodes(List<String> valid, List<String> invalid) {}

    /** The URL segment: {@code ch}, {@code de}, {@code at}, {@code uk}. */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Market of(String code) {
        return valueOf(code.trim().toUpperCase(Locale.ROOT));
    }

    /** E.g. fr-CH, de-AT, en-GB. */
    public Locale locale(Lang lang) {
        return Locale.of(lang.code(), region);
    }

    public List<Lang> languages() {
        return languages;
    }

    public String currency() {
        return currency;
    }

    public BigDecimal vatRate() {
        return vatRate;
    }

    public String phonePrefix() {
        return phonePrefix;
    }

    public String privacyLaw() {
        return privacyLaw;
    }

    public PostalCodes postal() {
        return postal;
    }

    public List<String> payments() {
        return payments;
    }

    public BigDecimal shippingFee() {
        return shippingFee;
    }

    public BigDecimal freeShippingFrom() {
        return freeShippingFrom;
    }

    /** Totals and sale prices are rounded to this step (CH: 5 centimes). */
    public BigDecimal roundingStep() {
        return roundingStep;
    }
}
