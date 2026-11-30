package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.Map;
import java.util.Optional;

/** A delivery address. {@code fullName} empty = leave the prefilled name as it is. */
public record Address(Optional<String> fullName, String street, String postal, String city) {

    private static final Map<Market, Address> BY_MARKET = Map.of(
            Market.CH, new Address(Optional.empty(), "Bahnhofstrasse 1", "8001", "Zürich"),
            Market.DE, new Address(Optional.empty(), "Unter den Linden 5", "10117", "Berlin"),
            Market.AT, new Address(Optional.empty(), "Stephansplatz 3", "1010", "Wien"),
            Market.UK, new Address(Optional.empty(), "10 Downing Street", "SW1A 2AA", "London"));

    /** A valid address in the market. */
    public static Address of(Market market) {
        return BY_MARKET.get(market);
    }

    public Address withPostal(String newPostal) {
        return new Address(fullName, street, newPostal, city);
    }
}
