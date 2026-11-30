package io.github.mikhaiprykhodko.qaplayground.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import java.util.regex.Pattern;

/**
 * Legacy account tools: no test ids, no labels, generated class names. This page object deliberately
 * shows CSS and XPath strategies — each with the reason it is needed here. Prefer role and label
 * locators wherever the markup allows them.
 */
public final class LegacyPage extends BasePage {

    // ---------------------------------------------------------------- order history (table)

    /** CSS + Playwright text pseudo-class: the table whose caption says "Order history". */
    public final Locator orderTable = page.locator("table.tbl:has(> caption:text-is(\"Order history\"))");

    /** Direct rows only ({@code :scope >}): the nested item tables inside detail rows are excluded. */
    public final Locator orderRows = orderTable.locator(":scope > tbody > tr.ordr");

    public final Locator lifetimeTotal = orderTable.locator("tfoot td.num");
    public final Locator reorderMessage = page.locator(".legacy__block .msg-ok").first();

    // ---------------------------------------------------------------- newsletter (no labels)

    public final Locator newsletter = page.locator("form[name=\"newsletter\"]");
    /** CSS attribute selector: there is no label, so getByLabel cannot work. */
    public final Locator email = newsletter.locator("input[name=\"email\"]");
    /** XPath from the caption text in the neighbouring cell — useful when even {@code name} is missing. */
    public final Locator nameByCaption =
            newsletter.locator("xpath=.//td[normalize-space()='Name:']/following-sibling::td[1]/input");

    public final Locator frequency = newsletter.locator("select[name=\"freq\"]");
    public final Locator agree = newsletter.locator("input[type=\"checkbox\"][name=\"agree\"]");
    /** {@code <input type="submit" value="…">} has role "button" with its value as the name. */
    public final Locator subscribeButton =
            newsletter.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Subscribe"));

    public final Locator clearButton =
            newsletter.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Clear"));
    /** The message sits AFTER the form: adjacent-sibling combinator. */
    public final Locator message = page.locator("form[name=\"newsletter\"] + .msg");

    // ---------------------------------------------------------------- third-party chat widget

    /** Class names are random per page load — only ARIA and the title are stable. */
    public final Locator chatBubble = page.getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(Pattern.compile("support chat", Pattern.CASE_INSENSITIVE)));

    public final Locator chatDialog =
            page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Support chat"));
    public final Locator chatLog = chatDialog.getByRole(AriaRole.LOG);
    public final Locator chatInput = chatDialog.getByPlaceholder("Type a message…");
    public final Locator chatSend =
            chatDialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Send message"));

    @SuppressWarnings("unused") // created through reflection by PlaywrightExtension (test parameters)
    public LegacyPage(Page page, MarketContext ctx) {
        super(page, ctx);
    }

    @Override
    protected String path() {
        return "legacy";
    }

    /** XPath: the row whose FIRST cell is the order number. */
    public Locator orderRow(String orderNo) {
        return page.locator(
                "xpath=//table[caption[normalize-space()='Order history']]/tbody/tr[td[1][normalize-space()='" + orderNo
                        + "']]");
    }

    /**
     * XPath: a cell by row AND column header text — the column index is computed from the header (count of
     * preceding th + 1), so the test survives reordered columns.
     */
    public Locator orderCell(String orderNo, String column) {
        return orderRow(orderNo)
                .locator("xpath=td[count(ancestor::table[1]/thead/tr/th[normalize-space()='" + column
                        + "']/preceding-sibling::th) + 1]");
    }

    /** XPath axis: the details row is the row FOLLOWING the order row. */
    public Locator detailsRow(String orderNo) {
        return orderRow(orderNo).locator("xpath=following-sibling::tr[1][contains(@class, \"dt\")]");
    }

    /** The nested items table inside a details row. */
    public Locator detailItems(String orderNo) {
        return detailsRow(orderNo).locator("table tbody tr");
    }

    /** Role + name inside a row: the "Details"/"Hide" link. */
    public Locator detailsLink(String orderNo) {
        return orderRow(orderNo)
                .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(Pattern.compile("Details|Hide")));
    }

    public Locator reorderButton(String orderNo) {
        return orderRow(orderNo).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Reorder"));
    }
}
