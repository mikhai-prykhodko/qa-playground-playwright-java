package io.github.mikhaiprykhodko.qaplayground.a11y;

import static java.util.Objects.requireNonNull;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Page-wide accessibility checks for what axe-core does not test. They know nothing about the page they
 * run on — every page of the site goes through the same checks. Each returns a list of problems in plain
 * words; empty means "accessible". The checks run in the browser (same scripts as the TS repo).
 */
public enum WcagCheck {
    PLACEHOLDER_AS_LABEL("3.3.2", "fields have a visible label, not just a placeholder") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("input[placeholder], textarea[placeholder]"), """
                    fields => fields
                      .filter(f => f.checkVisibility?.() ?? true)
                      .filter(f => !f.labels?.length && !f.getAttribute('aria-labelledby'))
                      .map(f => `field "${f.getAttribute('placeholder')}" only has a placeholder, no visible label`)""");
        }
    },
    AUTOCOMPLETE("1.3.5", "personal-data fields declare autocomplete") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("input"), """
                    inputs => inputs
                      .filter(i => i.checkVisibility?.() ?? true)
                      .filter(i => {
                        const type = i.getAttribute('type') ?? 'text';
                        const hint = `${i.getAttribute('name') ?? ''} ${i.getAttribute('data-testid') ?? ''}`.toLowerCase();
                        const personal = ['email', 'tel'].includes(type)
                          || /\\b(full-?name|first-?name|last-?name|fullname|name|street|city|postal|zip)\\b/.test(hint);
                        const ac = i.getAttribute('autocomplete');
                        return personal && (!ac || ac === 'off');
                      })
                      .map(i => `personal-data field "${i.getAttribute('name') ?? i.getAttribute('type')}" has no autocomplete`)""");
        }
    },
    REQUIRED_ANNOUNCED("3.3.2", "fields marked * are required for assistive tech too") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("label"), """
                    labels => labels.flatMap(label => {
                      const control = label.control;
                      if (!control || !/\\*/.test(label.textContent ?? '')) return [];
                      const required = control.required || control.getAttribute('aria-required') === 'true';
                      return required ? [] : [`"${label.textContent?.trim()}" is marked * but not required for assistive technology`];
                    })""");
        }
    },
    ALT_TEXT_QUALITY("1.1.1", "alt texts describe, decorative images are hidden") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("img[alt]"), """
                    imgs => imgs.flatMap(img => {
                      const alt = img.getAttribute('alt') ?? '';
                      if (/\\.(jpe?g|png|gif|svg|webp)$/i.test(alt)) return [`alt="${alt}" is a file name`];
                      if (/\\b(decorative|spacer|divider|ornament)\\b/i.test(alt))
                        return [`decorative image is announced as "${alt}" (should be alt="")`];
                      return [];
                    })""");
        }
    },
    CLICKABLE_NOT_FOCUSABLE("2.1.1", "everything clickable is keyboard-focusable") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("*"), """
                    els => els
                      .filter(el => getComputedStyle(el).cursor === 'pointer')
                      .filter(el => !el.closest('a[href], button, input, select, textarea, label, summary, [role="option"], [role="menuitem"], [tabindex]:not([tabindex="-1"])'))
                      .filter(el => !(el.parentElement && getComputedStyle(el.parentElement).cursor === 'pointer'))
                      .map(el => `"${(el.textContent ?? '').trim().slice(0, 50)}" is clickable but cannot be reached with the keyboard`)""");
        }
    },
    HEADING_ORDER("1.3.1", "heading levels are not skipped") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("h1, h2, h3, h4, h5, h6"), """
                    headings => {
                      const problems = [];
                      let previous = 1;
                      for (const h of headings) {
                        if (!(h.checkVisibility?.() ?? true)) continue;
                        const level = Number(h.tagName[1]);
                        if (level > previous + 1) problems.push(`heading level jumps from h${previous} to h${level}: "${h.textContent?.trim()}"`);
                        previous = level;
                      }
                      return problems;
                    }""");
        }
    },
    LINK_PURPOSE("2.4.4", "link texts say where they go") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("a[href]"), """
                    links => links
                      .filter(a => /^(click here|here|more|read more|link|hier|ici|qui|klicken sie hier|cliquez ici|clicca qui)$/i.test((a.textContent ?? '').trim()))
                      .map(a => `link text "${a.textContent?.trim()}" does not say where it goes`)""");
        }
    },
    NEW_WINDOW_WARNING("3.2.5", "links opening a new tab say so") {
        @Override
        List<String> run(Page page, Locator scope) {
            return all(scope.locator("a[target=\"_blank\"]"), """
                    links => links
                      .filter(a => !/(new (tab|window)|neue[nmr]? (tab|fenster)|nouvel(le)? (onglet|fenêtre)|nuova (scheda|finestra))/i
                        .test(`${a.textContent ?? ''} ${a.getAttribute('aria-label') ?? ''} ${a.getAttribute('title') ?? ''}`))
                      .map(a => `"${a.textContent?.trim()}" opens a new tab without saying so`)""");
        }
    },
    /**
     * Watches the page for 7s. WCAG 2.2.2 applies to content that updates on its own for MORE than 5
     * seconds (a 3-second countdown is fine): such content needs a pause control.
     */
    AUTO_UPDATING_CONTENT("2.2.2", "auto-updating content can be paused") {
        @Override
        @SuppressWarnings("unchecked") // evaluate returns plain JSON
        List<String> run(Page page, Locator scope) {
            List<String> changes = (List<String>) requireNonNull(scope.evaluate("""
                    async root => {
                      const seen = new Map();
                      const observer = new MutationObserver(mutations => {
                        for (const m of mutations) {
                          const el = (m.target.nodeType === Node.TEXT_NODE ? m.target.parentElement : m.target) ?? null;
                          if (el) seen.set(el, [...(seen.get(el) ?? []), performance.now()]);
                        }
                      });
                      const start = performance.now();
                      observer.observe(root, { subtree: true, childList: true, characterData: true });
                      await new Promise(r => setTimeout(r, 7000));
                      observer.disconnect();
                      // changed repeatedly AND still changing after 5s → it keeps updating on its own
                      return [...seen]
                        .filter(([, times]) => times.length >= 2 && times[times.length - 1] - start > 5000)
                        .map(([el]) => (el.textContent ?? '').trim().slice(0, 50));
                    }"""));

            if (changes.isEmpty()) {
                return List.of();
            }

            int pauseButtons = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(PAUSE))
                    .count();

            return pauseButtons > 0
                    ? List.of()
                    : changes.stream()
                            .map(text -> "\"" + text + "\" updates on its own and cannot be paused")
                            .toList();
        }
    },
    /** Needs {@code reducedMotion: reduce} emulated before the page opens (see {@link #prepare}). */
    REDUCED_MOTION("2.3.3", "animations stop when reduced motion is preferred") {
        @Override
        List<String> run(Page page, Locator scope) {
            return page(page, """
                    () => document.getAnimations()
                      .filter(a => a.playState === 'running' && a.effect?.getTiming().iterations === Infinity)
                      .map(a => `"${(a.effect.target?.textContent ?? '').trim().slice(0, 40)}" keeps animating although reduced motion is preferred`)""");
        }
    },
    /** Needs a 320px wide viewport (see {@link #prepare}). */
    REFLOW("1.4.10", "no horizontal scrolling at 320px width") {
        @Override
        List<String> run(Page page, Locator scope) {
            return page(page, """
                    () => {
                      const overflow = document.documentElement.scrollWidth - window.innerWidth;
                      if (overflow <= 1) return [];
                      // the innermost elements that stick out are the cause; content inside its own
                      // scroll/clip container (a swipeable nav strip) does not widen the page
                      const clipped = el => {
                        for (let p = el.parentElement; p && p !== document.body; p = p.parentElement) {
                          if (getComputedStyle(p).overflowX !== 'visible') return true;
                        }
                        return false;
                      };
                      const sticksOut = el => el.getBoundingClientRect().right > window.innerWidth + 1 && !clipped(el);
                      const culprits = [...document.body.querySelectorAll('*')]
                        .filter(el => sticksOut(el) && ![...el.children].some(sticksOut))
                        .slice(0, 3)
                        .map(el => {
                          const id = el.getAttribute('data-testid') ?? el.getAttribute('name') ?? el.id;
                          const text = (el.textContent ?? '').trim().slice(0, 30);
                          return `<${el.tagName.toLowerCase()}${id ? ` "${id}"` : ''}> ${Math.round(el.getBoundingClientRect().right)}px${text ? ` "${text}"` : ''}`;
                        });
                      return [`page scrolls horizontally by ${overflow}px at ${window.innerWidth}px width${culprits.length ? `; sticking out: ${culprits.join(', ')}` : ''}`];
                    }""");
        }
    };

    private static final Pattern PAUSE = Pattern.compile("pause|stop|anhalten|arrêter|ferma", Pattern.CASE_INSENSITIVE);

    private final String wcag;
    private final String title;

    WcagCheck(String wcag, String title) {
        this.wcag = wcag;
        this.title = title;
    }

    /** The WCAG success criterion, e.g. "1.4.10". */
    public String wcag() {
        return wcag;
    }

    public String title() {
        return title;
    }

    /** Browser conditions the check needs, set before the page opens. */
    public void prepare(Page page) {
        if (this == REDUCED_MOTION) {
            page.emulateMedia(new Page.EmulateMediaOptions()
                    .setReducedMotion(com.microsoft.playwright.options.ReducedMotion.REDUCE));
        }

        if (this == REFLOW) {
            page.setViewportSize(320, 720);
        }
    }

    /** Runs the check on the open page; {@code scope} is the part of the page to look at (main content). */
    public List<String> check(Page page, Locator scope) {
        return run(page, scope);
    }

    abstract List<String> run(Page page, Locator scope);

    @SuppressWarnings("unchecked") // evaluateAll returns plain JSON
    private static List<String> all(Locator elements, String script) {
        return (List<String>) requireNonNull(elements.evaluateAll(script));
    }

    @SuppressWarnings("unchecked") // evaluate returns plain JSON
    private static List<String> page(Page page, String script) {
        return (List<String>) requireNonNull(page.evaluate(script));
    }
}
