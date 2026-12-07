package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.AssertionResult;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AssertionEvaluatorTest {

    private static final IngestionOutcome INGESTED = new IngestionOutcome.Ingested("run-1", List.of(), List.of());

    private final CountingCheck check = new CountingCheck();
    private final AssertionRegistry registry = ScenarioFixtures.assertionRegistry(check);
    private final AssertionEvaluator evaluator =
            new AssertionEvaluator(registry, ScenarioFixtures.expectationBinder(registry));

    @Test
    void evaluate_expectationOfARegisteredType_returnsItsOutcome() {
        ParsedScenario scenario = singleHeadExpecting(expectation("first"));

        List<AssertionResult> results = evaluator.evaluate(scenario, INGESTED);

        assertThat(results).containsExactly(new AssertionResult("first", "test.check", AssertionOutcome.passed("checked")));
    }

    @Test
    void skipAll_twoExpectations_skipsEachWithoutEvaluating() {
        ParsedScenario scenario = singleHeadExpecting(expectation("first"), expectation("second"));

        List<AssertionResult> results = evaluator.skipAll(scenario, "stopped");

        assertThat(results).containsExactly(
                new AssertionResult("first", "test.check", AssertionOutcome.skipped("stopped")),
                new AssertionResult("second", "test.check", AssertionOutcome.skipped("stopped")));
        assertThat(check.invocations).isZero();
    }

    private static ParsedScenario singleHeadExpecting(ExpectationSpec... expectations) {
        ParsedScenario singleHead = ScenarioFixtures.parsedTestScenario("single-head", Map.of());
        return new ParsedScenario(singleHead.location(), singleHead.scenario(), singleHead.organizations(),
                singleHead.chain(), List.of(expectations));
    }

    private static ExpectationSpec expectation(String name) {
        return new ExpectationSpec("test.check", name, null, Map.of("count", 1));
    }

    @ProvenanceAssertion("test.check")
    static class CountingCheck implements Assertion<CountingCheck.Arguments> {

        public record Arguments(int count) {
        }

        int invocations;

        @Override
        public Class<Arguments> argumentType() {
            return Arguments.class;
        }

        @Override
        public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
            invocations++;
            return AssertionOutcome.passed("checked");
        }
    }
}
