package io.github.mikhaiprykhodko.qaplayground.junit;

import io.github.mikhaiprykhodko.qaplayground.config.Config;
import io.github.mikhaiprykhodko.qaplayground.data.KnownIssue;
import io.github.mikhaiprykhodko.qaplayground.data.KnownIssues;
import io.github.mikhaiprykhodko.qaplayground.data.MarketContext;
import io.qameta.allure.Allure;
import java.lang.reflect.Method;
import java.util.Optional;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.opentest4j.AssertionFailedError;
import org.opentest4j.TestAbortedException;

/**
 * Applies the {@link KnownIssues} register to every test. JUnit has no "expected failure" status like
 * Playwright's {@code test.fail()}, so a known failure becomes an aborted (skipped) test with the bug id
 * as the reason, and an unexpected pass becomes a failure.
 */
public final class KnownIssueExtension implements InvocationInterceptor {

    @Override
    public void interceptTestMethod(
            Invocation<Void> invocation,
            ReflectiveInvocationContext<Method> invocationContext,
            ExtensionContext context)
            throws Throwable {
        apply(invocation, context);
    }

    @Override
    public void interceptTestTemplateMethod(
            Invocation<Void> invocation,
            ReflectiveInvocationContext<Method> invocationContext,
            ExtensionContext context)
            throws Throwable {
        apply(invocation, context);
    }

    private static void apply(Invocation<Void> invocation, ExtensionContext context) throws Throwable {
        Optional<KnownIssue> issue = find(context);

        if (issue.isEmpty()) {
            invocation.proceed();

            return;
        }

        KnownIssue known = issue.get();

        Allure.parameter("known issue", known.toString());

        if (Config.reportKnownIssues()) {
            invocation.proceed(); // bug report run: fail for real

            return;
        }

        try {
            invocation.proceed();
        } catch (TestAbortedException e) {
            throw e; // skipped for another reason (no suitable data): keep that reason
        } catch (Throwable failure) {
            throw new TestAbortedException("Known issue " + known + " — " + firstLine(failure), failure);
        }

        throw new AssertionFailedError("Expected to fail because of known issue " + known
                + ", but it passed. The bug looks fixed: remove " + known.id() + " from KnownIssues.");
    }

    private static Optional<KnownIssue> find(ExtensionContext context) {
        String marketLang = MarketContext.of(Config.market(), Config.lang()).toString();
        String platform = KnownIssue.currentPlatform();

        return KnownIssues.ALL.stream()
                .filter(i -> i.appliesTo(context.getTags(), context.getDisplayName(), marketLang, platform))
                .findFirst();
    }

    private static String firstLine(Throwable failure) {
        String message = String.valueOf(failure.getMessage()).strip();
        int newline = message.indexOf('\n');

        return newline < 0 ? message : message.substring(0, newline);
    }
}
