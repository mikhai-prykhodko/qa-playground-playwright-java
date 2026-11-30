package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.List;

/** Every page the cross-cutting checks (axe, WCAG checks) visit, relative to /{market}/{lang}/. */
public final class SitePages {

    /**
     * "home" stands for the start page and "product" for a product page found by discovery; everything
     * else is a path.
     */
    public static final List<String> ALL = List.of(
            "home",
            "login",
            "forms",
            "dynamic",
            "tables",
            "frames",
            "dialogs",
            "shop",
            "cart",
            "legacy",
            "help",
            "contact",
            "campaign",
            "info/privacy",
            "product");

    private SitePages() {}
}
