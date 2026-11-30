package io.github.mikhaiprykhodko.qaplayground.meta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

import io.github.mikhaiprykhodko.qaplayground.data.KnownIssue;
import io.github.mikhaiprykhodko.qaplayground.data.KnownIssues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.engine.TestTag;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;

/**
 * Rules for test ids (the "lint:test-ids" of the TS repo), checked by listing every test WITHOUT running
 * it: each test method has exactly one id tag like {@code @Tag("CART-01")}, no two methods share an id,
 * and the known-issues register only points at ids that exist. Runs with {@code make test-ids} and in
 * {@code make check}; needs no browser and no app.
 *
 * <p>Ids are stable: never renumber, never reuse a deleted id — bug tickets and {@link KnownIssues}
 * point at them. A new test takes the next free number of its area.
 */
@Tag("meta")
@DisplayName("Test id rules")
class TestIdRulesTest {

    private static final Pattern ID = Pattern.compile("^[A-Z0-9]+-\\d{2}$");
    private static final String ROOT_PACKAGE = "io.github.mikhaiprykhodko.qaplayground";

    /** Test method ("LoginTest.standardUserCanLogInAndOut") → its id tags. */
    private static final Map<String, List<String>> IDS_BY_METHOD = new HashMap<>();

    @BeforeAll
    static void listAllTests() {
        TestPlan plan = LauncherFactory.create()
                .discover(LauncherDiscoveryRequestBuilder.request()
                        .selectors(selectPackage(ROOT_PACKAGE))
                        .build());

        for (TestIdentifier root : plan.getRoots()) {
            for (TestIdentifier test : plan.getDescendants(root)) {
                if (test.getSource().orElse(null) instanceof MethodSource method && !isMeta(test)) {
                    String name = method.getJavaClass().getSimpleName() + "." + method.getMethodName();

                    IDS_BY_METHOD.put(
                            name,
                            test.getTags().stream()
                                    .map(TestTag::getName)
                                    .filter(t -> ID.matcher(t).matches())
                                    .toList());
                }
            }
        }
    }

    @Test
    @DisplayName("every test has exactly one id")
    void everyTestHasExactlyOneId() {
        List<String> problems = new ArrayList<>();

        IDS_BY_METHOD.forEach((method, ids) -> {
            if (ids.size() != 1) {
                problems.add(method + (ids.isEmpty() ? " has no id" : " has several ids " + ids));
            }
        });

        assertThat(IDS_BY_METHOD).as("tests found").isNotEmpty();
        assertThat(problems).as("add one @Tag(\"AREA-NN\") per test").isEmpty();
    }

    @Test
    @DisplayName("no two tests share an id")
    void idsAreUnique() {
        Map<String, List<String>> methodsById = new HashMap<>();

        IDS_BY_METHOD.forEach((method, ids) -> ids.forEach(
                id -> methodsById.computeIfAbsent(id, k -> new ArrayList<>()).add(method)));

        assertThat(methodsById)
                .as("each id belongs to one test")
                .allSatisfy((id, methods) -> assertThat(methods).as(id).hasSize(1));
    }

    @Test
    @DisplayName("known issues point at existing test ids")
    void knownIssuesPointAtExistingTests() {
        List<String> existing =
                IDS_BY_METHOD.values().stream().flatMap(List::stream).toList();

        for (KnownIssue issue : KnownIssues.ALL) {
            assertThat(existing)
                    .as(issue.id() + " refers to tests that don't exist, so its marker would do nothing")
                    .containsAll(issue.tests());
        }
    }

    private static boolean isMeta(TestIdentifier test) {
        return test.getTags().contains(TestTag.create("meta"));
    }
}
