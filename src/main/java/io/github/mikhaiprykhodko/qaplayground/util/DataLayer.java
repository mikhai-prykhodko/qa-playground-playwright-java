package io.github.mikhaiprykhodko.qaplayground.util;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Page;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** The app pushes GA4 ecommerce events to window.dataLayer; these helpers read them. */
public final class DataLayer {

    private DataLayer() {}

    /** Entries currently in window.dataLayer. A full page load starts a new, empty dataLayer. */
    @SuppressWarnings("unchecked") // evaluate returns plain JSON
    public static List<Map<String, Object>> entries(Page page) {
        return (List<Map<String, Object>>) requireNonNull(page.evaluate("() => window.dataLayer ?? []"));
    }

    /** Events with this name in the current page's dataLayer. */
    public static List<Map<String, Object>> events(Page page, String name) {
        return entries(page).stream().filter(e -> name.equals(e.get("event"))).toList();
    }

    public static List<String> eventNames(Page page) {
        return entries(page).stream()
                .map(e -> (String) e.get("event"))
                .filter(Objects::nonNull)
                .toList();
    }

    /** The ecommerce block of an event. */
    @SuppressWarnings("unchecked") // plain JSON
    public static Map<String, Object> ecommerce(Map<String, Object> event) {
        return (Map<String, Object>) event.get("ecommerce");
    }

    /** The items of an event's ecommerce block. */
    @SuppressWarnings("unchecked") // plain JSON
    public static List<Map<String, Object>> items(Map<String, Object> event) {
        return (List<Map<String, Object>>) ecommerce(event).get("items");
    }

    /** A JSON number (Integer or Double from the browser) as BigDecimal, for exact comparisons. */
    public static BigDecimal number(Object value) {
        return new BigDecimal(String.valueOf(value));
    }

    /**
     * Records every dataLayer push across page loads — like Google Tag Manager, which has already SENT an
     * event before the next page load wipes window.dataLayer. Install before the first navigation.
     */
    public static List<Map<String, Object>> record(Page page) {
        List<Map<String, Object>> events = new CopyOnWriteArrayList<>();

        page.exposeFunction("__qaRecordDataLayer", args -> {
            @SuppressWarnings("unchecked") // plain JSON
            Map<String, Object> entry = (Map<String, Object>) args[0];

            events.add(entry);

            return true; // the page ignores the result
        });
        page.addInitScript("""
                const layer = [];
                const originalPush = layer.push.bind(layer);
                layer.push = (...entries) => {
                  entries.forEach((e) => window.__qaRecordDataLayer(JSON.parse(JSON.stringify(e))));
                  return originalPush(...entries);
                };
                window.dataLayer = layer;""");

        return events;
    }
}
