package io.github.mikhaiprykhodko.qaplayground.junit;

import io.github.mikhaiprykhodko.qaplayground.config.Config;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Only tests tagged {@code market} depend on the market and run in every one. All others (dialogs,
 * frames, locator techniques …) run in the reference market {@value #REFERENCE} only and are skipped,
 * with this reason, in the other markets — like the {@code @market} tag in the TS repo.
 */
public final class ReferenceMarketCondition implements ExecutionCondition {

    public static final String REFERENCE = "ch-de";
    public static final String MARKET_TAG = "market";

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        if (context.getTestMethod().isEmpty() || context.getTags().contains(MARKET_TAG)) {
            return ConditionEvaluationResult.enabled("market-specific (or a class)");
        }

        String current = MarketContext.of(Config.market(), Config.lang()).toString();

        return REFERENCE.equals(current)
                ? ConditionEvaluationResult.enabled("reference market")
                : ConditionEvaluationResult.disabled("Not market-specific: runs in the reference market " + REFERENCE
                        + " only (now " + current + ")");
    }
}
