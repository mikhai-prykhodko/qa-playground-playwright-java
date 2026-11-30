package io.github.mikhaiprykhodko.qaplayground.util;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Page;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Collects the user-facing text of the current page — visible text nodes AND the attributes people (and
 * screen readers) see: placeholder, aria-label, title, alt. The collection runs in the browser (same
 * script as the TS repo).
 *
 * <p>Skipped, because it is not UI text that the dictionary should translate: anything inside
 * translate="no" (names, reviews, codes, the brand); catalog content marked data-i18n="content" (unless
 * {@code includeContent}); sections in another language marked lang="…"; hidden elements, scripts, svg,
 * iframes; strings without two letters in a row, and plain numbers, prices and dates.
 */
public final class UiTexts {

    /** One piece of UI text: where it came from ("text" or the attribute) and a short element path. */
    public record UiText(String text, String source, String where) {}

    private static final String COLLECT = """
            ({ includeContent }) => {
              const pageLang = document.documentElement.lang;
              const SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'SVG', 'IFRAME', 'TEMPLATE']);
              const ATTRIBUTES = ['placeholder', 'aria-label', 'title', 'alt'];
              const NUMERIC = /^[\\p{Sc}A-Z]{0,3}\\s?[-+−]?[\\d.,'’\\s\\u00A0\\u202F/:%×]+\\s?[\\p{Sc}A-Z]{0,3}$/u;
              const excluded = (el) => {
                for (let e = el; e; e = e.parentElement) {
                  if (SKIP_TAGS.has(e.tagName.toUpperCase())) return true;
                  if (e.getAttribute('translate') === 'no') return true;
                  if (!includeContent && e.getAttribute('data-i18n') === 'content') return true;
                  const lang = e.getAttribute('lang');
                  if (lang && e !== document.documentElement && lang !== pageLang) return true;
                }
                return false;
              };
              const visible = (el) => el.checkVisibility?.({ visibilityProperty: true }) ?? true;
              const where = (el) => {
                const parts = [];
                for (let e = el; e && parts.length < 3 && e !== document.body; e = e.parentElement) {
                  const id = e.getAttribute('data-testid');
                  parts.unshift(id ? `${e.tagName.toLowerCase()}[data-testid=${id}]` : e.tagName.toLowerCase());
                }
                return parts.join(' > ');
              };
              const meaningful = (t) => /\\p{L}{2,}/u.test(t) && !NUMERIC.test(t);
              const out = [];
              const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
              for (let node = walker.nextNode(); node; node = walker.nextNode()) {
                const el = node.parentElement;
                const text = (node.textContent ?? '').replace(/\\s+/g, ' ').trim();
                // <option>s report as invisible while the list is closed, but users see them: judge by the <select>
                const target = el?.closest('select') ?? el;
                if (!el || !target || !text || !meaningful(text) || excluded(el) || !visible(target)) continue;
                out.push({ text, source: 'text', where: where(el) });
              }
              for (const el of document.body.querySelectorAll(ATTRIBUTES.map((a) => `[${a}]`).join(','))) {
                if (excluded(el) || !visible(el)) continue;
                for (const attr of ATTRIBUTES) {
                  const value = el.getAttribute(attr)?.trim();
                  if (value && meaningful(value)) out.push({ text: value, source: attr, where: where(el) });
                }
              }
              return out;
            }""";

    private UiTexts() {}

    public static List<UiText> collect(Page page) {
        return collect(page, false);
    }

    @SuppressWarnings("unchecked") // evaluate returns plain JSON: a list of maps
    public static List<UiText> collect(Page page, boolean includeContent) {
        List<Map<String, String>> raw = (List<Map<String, String>>)
                requireNonNull(page.evaluate(COLLECT, Map.of("includeContent", includeContent)));

        return raw.stream()
                .map(m -> new UiText(m.get("text"), m.get("source"), m.get("where")))
                .toList();
    }

    /** Pseudo-localized strings look like "[!! Wárénkórb~~ !!]". */
    public static boolean isPseudoLocalized(String text) {
        return text.contains("[!!") && text.contains("!!]");
    }

    /** One line per text, for readable failure messages. */
    public static String describe(List<UiText> texts) {
        return texts.stream()
                .map(t -> "  %-10s \"%s\"  ← %s".formatted(t.source(), t.text(), t.where()))
                .collect(Collectors.joining("\n"));
    }
}
